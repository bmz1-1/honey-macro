package com.example.data

import android.content.Context
import com.example.R
import com.example.model.MacroCatalog
import com.example.model.MacroProfile
import com.example.model.MacroScript
import com.example.model.MacroSession
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class MacroRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun observeProfiles(userId: String): Flow<List<MacroProfile>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/profiles"
        emitAll(
            db.collection("users").document(userId).collection("profiles")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        MacroProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeScripts(userId: String): Flow<List<MacroScript>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/scripts"
        emitAll(
            db.collection("users").document(userId).collection("scripts")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        MacroScript::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeSessions(userId: String): Flow<List<MacroSession>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/sessions"
        emitAll(
            db.collection("users").document(userId).collection("sessions")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(30)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        MacroSession::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun seedStarterDataIfEmpty(userId: String): Result<Unit> {
        val basePath = "users/$userId/profiles"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }

            val existingProfiles = db.collection("users").document(uid)
                .collection("profiles").limit(1).get().await()
            if (existingProfiles.isEmpty) {
                for (profile in MacroCatalog.starterProfiles(uid)) {
                    saveProfile(profile).getOrThrow()
                }
            }

            val existingScripts = db.collection("users").document(uid)
                .collection("scripts").limit(1).get().await()
            if (existingScripts.isEmpty) {
                for (script in MacroCatalog.starterScripts(uid)) {
                    saveScript(script).getOrThrow()
                }
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, basePath)
            Result.failure(e)
        }
    }

    suspend fun saveProfile(profile: MacroProfile): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val isNew = profile.id.isBlank()
        val colRef = db.collection("users").document(uid).collection("profiles")
        val docRef = if (isNew) colRef.document() else colRef.document(profile.id)

        return try {
            requireUserId()
            val cleanName = profile.name.trim().take(50).ifEmpty { "Honey Profile" }
            val cleanField = profile.targetField.trim().take(40).ifEmpty { "Pine Tree Forest" }
            val cleanPattern = profile.gatherPattern.trim().take(24).ifEmpty { "CORNER_SNAKE" }
            val cleanQuestGivers = profile.questGivers.trim().take(200)
            val cleanTokenPriority = profile.tokenPriority.trim().take(30).ifEmpty { "LINK_AND_ABILITY" }
            val cleanHiveStrategy = profile.hiveUpgradeStrategy.trim().take(30).ifEmpty { "BALANCED_SLOTS" }
            val cleanGearTier = profile.gearTargetTier.trim().take(40).ifEmpty { "PETAL_WAND" }
            val cleanRotationFields = profile.rotationFields.trim().take(280)
                .ifEmpty { "Pine Tree Forest,Blue Flower Field,Bamboo Field" }
            val rotationMins = profile.rotationMinutesPerField.coerceIn(3L, 120L)

            val jitter = profile.jitterPercent.coerceIn(0L, 40L)
            val microBreak = profile.microBreakMinutes.coerceIn(0L, 120L)
            val driftSens = profile.driftSensitivity.coerceIn(1L, 100L)
            val recalLoops = profile.recalibrateEveryLoops.coerceIn(1L, 50L)
            val cooldown = profile.reconnectCooldownSec.coerceIn(5L, 300L)

            if (isNew) {
                val payload = mapOf(
                    "userId" to uid,
                    "name" to cleanName,
                    "targetField" to cleanField,
                    "fieldRotationEnabled" to profile.fieldRotationEnabled,
                    "rotationFields" to cleanRotationFields,
                    "rotationMinutesPerField" to rotationMins,
                    "gatherPattern" to cleanPattern,
                    "autoQuestsEnabled" to profile.autoQuestsEnabled,
                    "questGivers" to cleanQuestGivers,
                    "autoTokenPickupEnabled" to profile.autoTokenPickupEnabled,
                    "tokenPriority" to cleanTokenPriority,
                    "autoHiveUpgradeEnabled" to profile.autoHiveUpgradeEnabled,
                    "hiveUpgradeStrategy" to cleanHiveStrategy,
                    "autoGearUpgradeEnabled" to profile.autoGearUpgradeEnabled,
                    "gearTargetTier" to cleanGearTier,
                    "antiBanEnabled" to profile.antiBanEnabled,
                    "jitterPercent" to jitter,
                    "bezierCurvePaths" to profile.bezierCurvePaths,
                    "microBreakMinutes" to microBreak,
                    "antiFieldDriftEnabled" to profile.antiFieldDriftEnabled,
                    "driftSensitivity" to driftSens,
                    "recalibrateEveryLoops" to recalLoops,
                    "autoReconnectEnabled" to profile.autoReconnectEnabled,
                    "reconnectCooldownSec" to cooldown,
                    "active" to profile.active,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
                docRef.collection("versions").document().set(
                    payload + mapOf("versionSavedAt" to FieldValue.serverTimestamp())
                ).await()
            } else {
                val updates = mapOf(
                    "name" to cleanName,
                    "targetField" to cleanField,
                    "fieldRotationEnabled" to profile.fieldRotationEnabled,
                    "rotationFields" to cleanRotationFields,
                    "rotationMinutesPerField" to rotationMins,
                    "gatherPattern" to cleanPattern,
                    "autoQuestsEnabled" to profile.autoQuestsEnabled,
                    "questGivers" to cleanQuestGivers,
                    "autoTokenPickupEnabled" to profile.autoTokenPickupEnabled,
                    "tokenPriority" to cleanTokenPriority,
                    "autoHiveUpgradeEnabled" to profile.autoHiveUpgradeEnabled,
                    "hiveUpgradeStrategy" to cleanHiveStrategy,
                    "autoGearUpgradeEnabled" to profile.autoGearUpgradeEnabled,
                    "gearTargetTier" to cleanGearTier,
                    "antiBanEnabled" to profile.antiBanEnabled,
                    "jitterPercent" to jitter,
                    "bezierCurvePaths" to profile.bezierCurvePaths,
                    "microBreakMinutes" to microBreak,
                    "antiFieldDriftEnabled" to profile.antiFieldDriftEnabled,
                    "driftSensitivity" to driftSens,
                    "recalibrateEveryLoops" to recalLoops,
                    "autoReconnectEnabled" to profile.autoReconnectEnabled,
                    "reconnectCooldownSec" to cooldown,
                    "active" to profile.active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                // Snapshot the existing document before overwriting it, so rollback restores the prior state.
                val previousData = docRef.get().await().data
                    ?: throw IllegalStateException("The profile could not be read before saving.")
                docRef.collection("versions").document().set(
                    previousData + mapOf("versionSavedAt" to FieldValue.serverTimestamp())
                ).await()
                docRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isNew) OperationType.CREATE else OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun restoreLatestProfileVersion(profileId: String): Result<MacroProfile> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            requireUserId()
            require(profileId.isNotBlank()) { "Profile ID cannot be blank" }
            val versions = db.collection("users").document(uid)
                .collection("profiles").document(profileId)
                .collection("versions")
                .orderBy("versionSavedAt", Query.Direction.DESCENDING)
                .limit(2)
                .get().await()
            val previous = versions.documents.firstOrNull()
                ?: return Result.failure(IllegalStateException("No saved restore points exist for this profile yet."))
            val restored = previous.toObject(MacroProfile::class.java)
                ?: return Result.failure(IllegalStateException("The saved profile version could not be read."))
            Result.success(restored.copy(id = profileId, userId = uid))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.READ, "users/$uid/profiles/$profileId/versions")
            Result.failure(e)
        }
    }

    suspend fun activateProfile(targetProfileId: String, allProfileIds: List<String>): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid/profiles/$targetProfileId"
        return try {
            requireUserId()
            require(targetProfileId.isNotBlank()) { "Profile ID cannot be blank" }
            val batch = db.batch()
            val colRef = db.collection("users").document(uid).collection("profiles")
            for (id in allProfileIds) {
                if (id.isNotBlank()) {
                    batch.update(
                        colRef.document(id),
                        mapOf(
                            "active" to (id == targetProfileId),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteProfile(profileId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val docRef = db.collection("users").document(uid).collection("profiles").document(profileId)
        return try {
            requireUserId()
            require(profileId.isNotBlank()) { "Profile ID cannot be blank" }
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun saveScript(script: MacroScript): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val isNew = script.id.isBlank()
        val colRef = db.collection("users").document(uid).collection("scripts")
        val docRef = if (isNew) colRef.document() else colRef.document(script.id)

        return try {
            requireUserId()
            val cleanTitle = script.title.trim().take(60).ifEmpty { "Custom Script" }
            val cleanDesc = script.description.trim().take(200)
            val cleanCategory = script.category.trim().take(24).ifEmpty { "CUSTOM" }
            val cleanBody = script.scriptBody.trim().take(4000).ifEmpty { "WAIT SECONDS=2" }
            val cleanLoops = script.loopCount.coerceIn(0L, 9999L)
            val cleanCycle = script.estimatedCycleSec.coerceIn(1L, 3600L)

            if (isNew) {
                val payload = mapOf(
                    "userId" to uid,
                    "title" to cleanTitle,
                    "description" to cleanDesc,
                    "category" to cleanCategory,
                    "loopCount" to cleanLoops,
                    "estimatedCycleSec" to cleanCycle,
                    "scriptBody" to cleanBody,
                    "antiBanWrapped" to script.antiBanWrapped,
                    "pinned" to script.pinned,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                val updates = mapOf(
                    "title" to cleanTitle,
                    "description" to cleanDesc,
                    "category" to cleanCategory,
                    "loopCount" to cleanLoops,
                    "estimatedCycleSec" to cleanCycle,
                    "scriptBody" to cleanBody,
                    "antiBanWrapped" to script.antiBanWrapped,
                    "pinned" to script.pinned,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isNew) OperationType.CREATE else OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteScript(scriptId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val docRef = db.collection("users").document(uid).collection("scripts").document(scriptId)
        return try {
            requireUserId()
            require(scriptId.isNotBlank()) { "Script ID cannot be blank" }
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun logSession(session: MacroSession): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val docRef = db.collection("users").document(uid).collection("sessions").document()
        return try {
            requireUserId()
            val payload = mapOf(
                "userId" to uid,
                "profileName" to session.profileName.trim().take(60).ifEmpty { "Honey Profile" },
                "targetField" to session.targetField.trim().take(40).ifEmpty { "Pine Tree Forest" },
                "durationSeconds" to session.durationSeconds.coerceIn(0L, 604800L),
                "honeyEarned" to session.honeyEarned.coerceIn(0L, 1_000_000_000_000L),
                "honeyPerHour" to session.honeyPerHour.coerceIn(0L, 1_000_000_000_000L),
                "tokensCollected" to session.tokensCollected.coerceIn(0L, 10_000_000L),
                "questsCompleted" to session.questsCompleted.coerceIn(0L, 10_000L),
                "upgradesPerformed" to session.upgradesPerformed.coerceIn(0L, 10_000L),
                "driftCorrections" to session.driftCorrections.coerceIn(0L, 100_000L),
                "reconnectCount" to session.reconnectCount.coerceIn(0L, 1_000L),
                "antiBanScore" to session.antiBanScore.coerceIn(0L, 100L),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteSession(sessionId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val docRef = db.collection("users").document(uid).collection("sessions").document(sessionId)
        return try {
            requireUserId()
            require(sessionId.isNotBlank()) { "Session ID cannot be blank" }
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }
}
