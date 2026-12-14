package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class FeederRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(expectedUserId: String? = null): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        if (expectedUserId != null) {
            check(uid == expectedUserId) { "Signed-in user changed; refusing cross-user access." }
        }
        return uid
    }

    private fun configDoc(uid: String) =
        db.collection("users")
            .document(uid)
            .collection("config")
            .document(SubstationConstraints.CONFIG_DOC_ID)

    private fun feedersCollection(uid: String) =
        db.collection("users")
            .document(uid)
            .collection("feeders")

    private fun managedUsersCollection(uid: String) =
        db.collection("users")
            .document(uid)
            .collection("managed_users")

    fun observeConfig(userId: String): Flow<SubstationConfig?> = flow {
        val uid = requireUserId(userId)
        val docRef = configDoc(uid)
        val path = docRef.path
        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            SubstationConfig::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else {
                        null
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeFeeders(userId: String): Flow<List<Feeder>> = flow {
        val uid = requireUserId(userId)
        val colRef = feedersCollection(uid)
        val path = colRef.path
        emitAll(
            colRef.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Feeder::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(
                        compareBy<Feeder> { it.displayOrder }
                            .thenBy { it.createdAt ?: Timestamp(0, 0) }
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeManagedUsers(userId: String): Flow<List<ManagedUser>> = flow {
        val uid = requireUserId(userId)
        val colRef = managedUsersCollection(uid)
        val path = colRef.path
        emitAll(
            colRef.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ManagedUser::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureInitialized(userId: String): Result<Unit> {
        var currentPath = "users/$userId/config/${SubstationConstraints.CONFIG_DOC_ID}"
        return try {
            val uid = requireUserId(userId)
            val cfgRef = configDoc(uid)
            currentPath = cfgRef.path
            val snapshot = cfgRef.get().await()

            var shouldSeedDefaults = false
            if (!snapshot.exists()) {
                val initialConfig = mapOf(
                    "userId" to uid,
                    "substationName" to SubstationConstraints.DEFAULT_SUBSTATION_NAME,
                    "operatorId" to SubstationConstraints.SUPER_ADMIN_ID,
                    "operatorPinHash" to SubstationConstraints.SUPER_ADMIN_HASH,
                    "operatorPinSalt" to SubstationConstraints.SUPER_ADMIN_SALT,
                    "initializedDefaults" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                cfgRef.set(initialConfig).await()
                shouldSeedDefaults = true
            } else {
                val existing = snapshot.toObject(
                    SubstationConfig::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
                shouldSeedDefaults = existing?.initializedDefaults == false
            }

            if (shouldSeedDefaults) {
                val feedersCol = feedersCollection(uid)
                currentPath = feedersCol.path
                val existingFeeders = feedersCol.get().await()
                if (existingFeeders.isEmpty) {
                    val starterFeeders = listOf(
                        StarterFeeder(
                            name = "Gazole 33 kV Incoming",
                            code = "33 kV • INC-01",
                            area = "Main Grid Incomer & Busbar",
                            substationName = "Gazole 33/11 kV S/S",
                            powerOn = true,
                            outageReason = "",
                            estimatedRestoration = "",
                            displayOrder = 1L
                        ),
                        StarterFeeder(
                            name = "Babupur Feeder",
                            code = "11 kV • F-01",
                            area = "Babupur Town & Main Market",
                            substationName = "Gazole 33/11 kV S/S",
                            powerOn = true,
                            outageReason = "",
                            estimatedRestoration = "",
                            displayOrder = 2L
                        ),
                        StarterFeeder(
                            name = "Deotala Feeder",
                            code = "11 kV • F-02",
                            area = "Deotala East & Industrial Belt",
                            substationName = "Deotala 33/11 kV S/S",
                            powerOn = true,
                            outageReason = "",
                            estimatedRestoration = "",
                            displayOrder = 3L
                        ),
                        StarterFeeder(
                            name = "Feeder 1",
                            code = "11 kV • F-03",
                            area = "Central Hospital & Civic Zone",
                            substationName = "Gazole 33/11 kV S/S",
                            powerOn = true,
                            outageReason = "",
                            estimatedRestoration = "",
                            displayOrder = 4L
                        ),
                        StarterFeeder(
                            name = "Feeder 2",
                            code = "11 kV • F-04",
                            area = "South Rural & Agricultural Line",
                            substationName = "Deotala 33/11 kV S/S",
                            powerOn = false,
                            outageReason = "Scheduled Maintenance",
                            estimatedRestoration = "Today, 05:00 PM",
                            displayOrder = 5L
                        )
                    )
                    val batch = db.batch()
                    starterFeeders.forEach { starter ->
                        val docRef = feedersCol.document()
                        batch.set(
                            docRef,
                            mapOf(
                                "userId" to uid,
                                "name" to starter.name,
                                "code" to starter.code,
                                "area" to starter.area,
                                "substationName" to starter.substationName,
                                "powerOn" to starter.powerOn,
                                "outageReason" to starter.outageReason,
                                "estimatedRestoration" to starter.estimatedRestoration,
                                "displayOrder" to starter.displayOrder,
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                    batch.update(
                        cfgRef,
                        mapOf(
                            "initializedDefaults" to true,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    batch.commit().await()
                } else {
                    currentPath = cfgRef.path
                    cfgRef.update(
                        mapOf(
                            "initializedDefaults" to true,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, currentPath)
            Result.failure(e)
        }
    }

    suspend fun refreshFromServer(userId: String): Result<Int> {
        var path = "users/$userId/feeders"
        return try {
            val uid = requireUserId(userId)
            val colRef = feedersCollection(uid)
            path = colRef.path
            val snapshot = try {
                colRef.get(Source.SERVER).await()
            } catch (_: Exception) {
                colRef.get().await()
            }
            Result.success(snapshot.size())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    suspend fun updateSubstationName(userId: String, rawName: String): Result<Unit> {
        var path = "users/$userId/config/${SubstationConstraints.CONFIG_DOC_ID}"
        return try {
            val uid = requireUserId(userId)
            val name = rawName.trim()
            require(name.length in SubstationConstraints.MIN_SUBSTATION_NAME..SubstationConstraints.MAX_SUBSTATION_NAME) {
                "Substation name must be between 1 and ${SubstationConstraints.MAX_SUBSTATION_NAME} characters."
            }
            val docRef = configDoc(uid)
            path = docRef.path
            docRef.update(
                mapOf(
                    "substationName" to name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun createManagedUser(
        userId: String,
        rawDisplayName: String,
        rawLoginId: String,
        rawPassword: String,
        role: ManagedUserRole
    ): Result<Unit> {
        var path = "users/$userId/managed_users"
        return try {
            val uid = requireUserId(userId)
            val displayName = rawDisplayName.trim()
            val loginId = rawLoginId.trim()
            val password = rawPassword.trim()

            require(displayName.length in SubstationConstraints.MIN_USER_DISPLAY_NAME..SubstationConstraints.MAX_USER_DISPLAY_NAME) {
                "Name must be 1–${SubstationConstraints.MAX_USER_DISPLAY_NAME} characters."
            }
            require(loginId.length in SubstationConstraints.MIN_LOGIN_ID..SubstationConstraints.MAX_LOGIN_ID) {
                "User ID must be ${SubstationConstraints.MIN_LOGIN_ID}–${SubstationConstraints.MAX_LOGIN_ID} characters."
            }
            require(SubstationConstraints.LOGIN_ID_REGEX.matches(loginId)) {
                "User ID can only contain letters, numbers, dots, hyphens, and underscores."
            }
            require(!loginId.equals(SubstationConstraints.SUPER_ADMIN_ID, ignoreCase = true)) {
                "User ID '${SubstationConstraints.SUPER_ADMIN_ID}' is reserved for the Super Admin."
            }
            require(password.length in SubstationConstraints.MIN_PASSWORD_LENGTH..SubstationConstraints.MAX_PASSWORD_LENGTH) {
                "Password must be ${SubstationConstraints.MIN_PASSWORD_LENGTH}–${SubstationConstraints.MAX_PASSWORD_LENGTH} characters."
            }

            val docRef = managedUsersCollection(uid).document()
            path = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "displayName" to displayName,
                "loginId" to loginId,
                "password" to password,
                "role" to role.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateManagedUser(
        userId: String,
        accountId: String,
        rawDisplayName: String,
        rawPassword: String,
        role: ManagedUserRole
    ): Result<Unit> {
        var path = "users/$userId/managed_users/$accountId"
        return try {
            val uid = requireUserId(userId)
            require(accountId.isNotBlank()) { "Account ID cannot be blank." }
            val displayName = rawDisplayName.trim()
            val password = rawPassword.trim()

            require(displayName.length in SubstationConstraints.MIN_USER_DISPLAY_NAME..SubstationConstraints.MAX_USER_DISPLAY_NAME) {
                "Name must be 1–${SubstationConstraints.MAX_USER_DISPLAY_NAME} characters."
            }
            require(password.length in SubstationConstraints.MIN_PASSWORD_LENGTH..SubstationConstraints.MAX_PASSWORD_LENGTH) {
                "Password must be ${SubstationConstraints.MIN_PASSWORD_LENGTH}–${SubstationConstraints.MAX_PASSWORD_LENGTH} characters."
            }

            val docRef = managedUsersCollection(uid).document(accountId)
            path = docRef.path
            docRef.update(
                mapOf(
                    "displayName" to displayName,
                    "password" to password,
                    "role" to role.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteManagedUser(userId: String, accountId: String): Result<Unit> {
        var path = "users/$userId/managed_users/$accountId"
        return try {
            val uid = requireUserId(userId)
            require(accountId.isNotBlank()) { "Account ID cannot be blank." }
            val docRef = managedUsersCollection(uid).document(accountId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun addFeeder(
        userId: String,
        rawName: String,
        rawCode: String,
        rawArea: String,
        rawSubstationName: String = "",
        powerOn: Boolean,
        rawOutageReason: String,
        rawEstimatedRestoration: String,
        displayOrder: Long
    ): Result<Unit> {
        var path = "users/$userId/feeders"
        return try {
            val uid = requireUserId(userId)
            val name = rawName.trim()
            val code = rawCode.trim()
            val area = rawArea.trim()
            val substationName = rawSubstationName.trim()
            val outageReason = if (powerOn) "" else rawOutageReason.trim()
            val estimatedRestoration = if (powerOn) "" else rawEstimatedRestoration.trim()
            val safeOrder = displayOrder.coerceIn(0L, SubstationConstraints.MAX_DISPLAY_ORDER)

            require(name.length in SubstationConstraints.MIN_FEEDER_NAME..SubstationConstraints.MAX_FEEDER_NAME) {
                "Feeder name must be 1–${SubstationConstraints.MAX_FEEDER_NAME} characters."
            }
            require(code.length <= SubstationConstraints.MAX_FEEDER_CODE) {
                "Feeder code must be at most ${SubstationConstraints.MAX_FEEDER_CODE} characters."
            }
            require(area.length <= SubstationConstraints.MAX_FEEDER_AREA) {
                "Coverage area must be at most ${SubstationConstraints.MAX_FEEDER_AREA} characters."
            }
            require(substationName.length <= SubstationConstraints.MAX_SUBSTATION_NAME) {
                "Substation name must be at most ${SubstationConstraints.MAX_SUBSTATION_NAME} characters."
            }
            require(outageReason.length <= SubstationConstraints.MAX_OUTAGE_REASON) {
                "Outage reason must be at most ${SubstationConstraints.MAX_OUTAGE_REASON} characters."
            }
            require(estimatedRestoration.length <= SubstationConstraints.MAX_ESTIMATED_RESTORATION) {
                "Restoration estimate must be at most ${SubstationConstraints.MAX_ESTIMATED_RESTORATION} characters."
            }

            val docRef = feedersCollection(uid).document()
            path = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "name" to name,
                "code" to code,
                "area" to area,
                "substationName" to substationName,
                "powerOn" to powerOn,
                "outageReason" to outageReason,
                "estimatedRestoration" to estimatedRestoration,
                "displayOrder" to safeOrder,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleFeederPower(
        userId: String,
        feederId: String,
        powerOn: Boolean,
        rawOutageReason: String,
        rawEstimatedRestoration: String
    ): Result<Unit> {
        var path = "users/$userId/feeders/$feederId"
        return try {
            val uid = requireUserId(userId)
            require(feederId.isNotBlank()) { "Feeder ID cannot be blank." }
            val outageReason = if (powerOn) "" else rawOutageReason.trim()
            val estimatedRestoration = if (powerOn) "" else rawEstimatedRestoration.trim()
            require(outageReason.length <= SubstationConstraints.MAX_OUTAGE_REASON) {
                "Outage reason must be at most ${SubstationConstraints.MAX_OUTAGE_REASON} characters."
            }
            require(estimatedRestoration.length <= SubstationConstraints.MAX_ESTIMATED_RESTORATION) {
                "Restoration estimate must be at most ${SubstationConstraints.MAX_ESTIMATED_RESTORATION} characters."
            }
            val docRef = feedersCollection(uid).document(feederId)
            path = docRef.path
            docRef.update(
                mapOf(
                    "powerOn" to powerOn,
                    "outageReason" to outageReason,
                    "estimatedRestoration" to estimatedRestoration,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateFeederDetails(
        userId: String,
        feederId: String,
        rawName: String,
        rawCode: String,
        rawArea: String,
        rawSubstationName: String = "",
        displayOrder: Long
    ): Result<Unit> {
        var path = "users/$userId/feeders/$feederId"
        return try {
            val uid = requireUserId(userId)
            require(feederId.isNotBlank()) { "Feeder ID cannot be blank." }
            val name = rawName.trim()
            val code = rawCode.trim()
            val area = rawArea.trim()
            val substationName = rawSubstationName.trim()
            val safeOrder = displayOrder.coerceIn(0L, SubstationConstraints.MAX_DISPLAY_ORDER)
            require(name.length in SubstationConstraints.MIN_FEEDER_NAME..SubstationConstraints.MAX_FEEDER_NAME) {
                "Feeder name must be 1–${SubstationConstraints.MAX_FEEDER_NAME} characters."
            }
            require(code.length <= SubstationConstraints.MAX_FEEDER_CODE) {
                "Feeder code must be at most ${SubstationConstraints.MAX_FEEDER_CODE} characters."
            }
            require(area.length <= SubstationConstraints.MAX_FEEDER_AREA) {
                "Coverage area must be at most ${SubstationConstraints.MAX_FEEDER_AREA} characters."
            }
            require(substationName.length <= SubstationConstraints.MAX_SUBSTATION_NAME) {
                "Substation name must be at most ${SubstationConstraints.MAX_SUBSTATION_NAME} characters."
            }
            val docRef = feedersCollection(uid).document(feederId)
            path = docRef.path
            docRef.update(
                mapOf(
                    "name" to name,
                    "code" to code,
                    "area" to area,
                    "substationName" to substationName,
                    "displayOrder" to safeOrder,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteFeeder(userId: String, feederId: String): Result<Unit> {
        var path = "users/$userId/feeders/$feederId"
        return try {
            val uid = requireUserId(userId)
            require(feederId.isNotBlank()) { "Feeder ID cannot be blank." }
            val docRef = feedersCollection(uid).document(feederId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private data class StarterFeeder(
        val name: String,
        val code: String,
        val area: String,
        val substationName: String,
        val powerOn: Boolean,
        val outageReason: String,
        val estimatedRestoration: String,
        val displayOrder: Long
    )
}
