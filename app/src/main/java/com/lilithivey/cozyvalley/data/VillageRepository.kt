package com.lilithivey.cozyvalley.data

import android.content.Context
import com.lilithivey.cozyvalley.R
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class VillageRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        }
        return uid
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    fun observeProfile(): Flow<VillageProfile?> = flow {
        val uid = requireUserId()
        val path = "users/$uid"
        emitAll(
            userDoc(uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObject(
                        VillageProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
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

    fun observePlots(): Flow<List<FarmPlot>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/plots"
        emitAll(
            userDoc(uid).collection("plots")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FarmPlot::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(compareBy({ it.gridY }, { it.gridX }))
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

    fun observeFurniture(): Flow<List<PlacedFurniture>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/furniture"
        emitAll(
            userDoc(uid).collection("furniture")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        PlacedFurniture::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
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

    fun observeFishJournal(): Flow<List<FishRecord>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/fish"
        emitAll(
            userDoc(uid).collection("fish")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FishRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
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

    suspend fun ensureStarterVillageSeeded(): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val profileRef = userDoc(uid)
            path = profileRef.path
            val existing = profileRef.get().await()
            if (!existing.exists()) {
                val batch = db.batch()
                val profilePayload = mapOf(
                    "userId" to uid,
                    "villageName" to "Cozy Valley",
                    "coins" to 140L,
                    "dayCount" to 1L,
                    "timeOfDayHours" to 17.1,
                    "timeSpeedMultiplier" to 1L,
                    "timePaused" to false,
                    "playerX" to 5.4,
                    "playerY" to 5.8,
                    "playerFacing" to Facing.SOUTH.name,
                    "avatarSkin" to SkinTone.WARM.name,
                    "avatarHairStyle" to HairStyle.BOB.name,
                    "avatarHairColor" to HairColor.CHESTNUT.name,
                    "avatarOutfit" to OutfitStyle.OVERALLS.name,
                    "avatarOutfitColor" to OutfitColor.SAGE.name,
                    "avatarHat" to HatStyle.SUNHAT.name,
                    "avatarAccessory" to AccessoryStyle.BACKPACK.name,
                    "seedsTurnip" to 4L,
                    "seedsStrawberry" to 2L,
                    "seedsSunflower" to 2L,
                    "seedsPumpkin" to 1L,
                    "seedsLavender" to 1L,
                    "harvestCount" to 0L,
                    "totalFishCaught" to 0L,
                    "ownedFurniture" to FurnitureCatalog.defaultOwnedIds,
                    "musicEnabled" to true,
                    "sfxEnabled" to true,
                    "musicVolume" to 0.45,
                    "sfxVolume" to 0.65,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                batch.set(profileRef, profilePayload)

                // Seed 3x3 garden plots near the cottage
                val starterPlots = listOf(
                    Triple(0, 2 to 6, Triple(PlotStage.READY, CropType.SUNFLOWER, 1.0)),
                    Triple(1, 3 to 6, Triple(PlotStage.WATERED, CropType.STRAWBERRY, 0.65)),
                    Triple(2, 4 to 6, Triple(PlotStage.PLANTED, CropType.TURNIP, 0.3)),
                    Triple(3, 2 to 7, Triple(PlotStage.READY, CropType.LAVENDER, 1.0)),
                    Triple(4, 3 to 7, Triple(PlotStage.EMPTY, CropType.NONE, 0.0)),
                    Triple(5, 4 to 7, Triple(PlotStage.EMPTY, CropType.NONE, 0.0)),
                    Triple(6, 2 to 8, Triple(PlotStage.WATERED, CropType.PUMPKIN, 0.5)),
                    Triple(7, 3 to 8, Triple(PlotStage.EMPTY, CropType.NONE, 0.0)),
                    Triple(8, 4 to 8, Triple(PlotStage.EMPTY, CropType.NONE, 0.0))
                )
                for ((idx, coords, state) in starterPlots) {
                    val plotRef = profileRef.collection("plots").document("plot_$idx")
                    batch.set(
                        plotRef,
                        mapOf(
                            "userId" to uid,
                            "gridX" to coords.first.toLong(),
                            "gridY" to coords.second.toLong(),
                            "stage" to state.first.name,
                            "cropType" to state.second.name,
                            "growthProgress" to state.third,
                            "watered" to (state.first == PlotStage.WATERED || state.first == PlotStage.READY),
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                // Seed cozy cottage interior starter furniture
                val starterFurniture = listOf(
                    Triple("furn_hearth", "hearth_fireplace", Triple(1L, 0L, 0L)),
                    Triple("furn_rug", "woven_rug", Triple(2L, 2L, 0L)),
                    Triple("furn_table", "oak_table", Triple(2L, 2L, 0L)),
                    Triple("furn_lamp", "table_lamp", Triple(4L, 1L, 0L)),
                    Triple("furn_plant", "monstera_plant", Triple(0L, 3L, 0L)),
                    Triple("furn_bed", "quilt_bed", Triple(4L, 3L, 0L))
                )
                for ((docId, catalogId, pos) in starterFurniture) {
                    val furnRef = profileRef.collection("furniture").document(docId)
                    batch.set(
                        furnRef,
                        mapOf(
                            "userId" to uid,
                            "catalogId" to catalogId,
                            "roomX" to pos.first,
                            "roomY" to pos.second,
                            "rotation" to pos.third,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfileFields(fields: Map<String, Any?>): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid)
            path = ref.path
            val payload = mutableMapOf<String, Any>()
            fields.forEach { (k, v) ->
                if (v != null) payload[k] = v
            }
            payload["updatedAt"] = FieldValue.serverTimestamp()
            ref.update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updatePlot(
        plotId: String,
        stage: PlotStage,
        cropType: CropType,
        growthProgress: Double,
        watered: Boolean
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/plots/$plotId"
        return try {
            val uid = requireUserId()
            require(plotId.isNotBlank()) { "plotId must not be blank" }
            val ref = userDoc(uid).collection("plots").document(plotId)
            path = ref.path
            ref.update(
                mapOf(
                    "stage" to stage.name,
                    "cropType" to cropType.name,
                    "growthProgress" to growthProgress.coerceIn(0.0, 1.0),
                    "watered" to watered,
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

    suspend fun placeFurniture(
        catalogId: String,
        roomX: Int,
        roomY: Int,
        rotation: Int
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/furniture"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("furniture").document("furn_${System.currentTimeMillis()}")
            path = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "catalogId" to catalogId.take(40),
                    "roomX" to roomX.coerceIn(0, 5).toLong(),
                    "roomY" to roomY.coerceIn(0, 5).toLong(),
                    "rotation" to rotation.coerceIn(0, 3).toLong(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateFurniture(
        itemId: String,
        roomX: Int,
        roomY: Int,
        rotation: Int
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/furniture/$itemId"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("furniture").document(itemId)
            path = ref.path
            ref.update(
                mapOf(
                    "roomX" to roomX.coerceIn(0, 5).toLong(),
                    "roomY" to roomY.coerceIn(0, 5).toLong(),
                    "rotation" to rotation.coerceIn(0, 3).toLong(),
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

    suspend fun removeFurniture(itemId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/furniture/$itemId"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("furniture").document(itemId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun recordFishCatch(
        species: FishSpecies,
        lengthCm: Float,
        phase: DayPhase,
        existingRecord: FishRecord?
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/fish/${species.id}"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("fish").document(species.id)
            path = ref.path
            if (existingRecord == null) {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "speciesId" to species.id,
                        "caughtCount" to 1L,
                        "bestLengthCm" to lengthCm.toDouble().coerceIn(0.0, 300.0),
                        "firstTimePhase" to phase.name,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val newBest = maxOf(existingRecord.bestLengthCm, lengthCm.toDouble())
                ref.update(
                    mapOf(
                        "caughtCount" to (existingRecord.caughtCount + 1L).coerceAtMost(99999L),
                        "bestLengthCm" to newBest.coerceIn(0.0, 300.0),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }
}
