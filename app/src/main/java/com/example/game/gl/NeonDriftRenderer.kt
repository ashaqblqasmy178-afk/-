package com.example.game.gl

import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.game.audio.SoundEffectsPlayer
import com.example.game.model.GameHudState
import com.example.game.model.GamePhase
import com.example.game.model.ObstacleType
import com.example.game.model.PickupType
import com.example.game.model.ShipStyle
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

class NeonDriftRenderer(
    private val soundPlayer: SoundEffectsPlayer,
    private val onHudUpdate: (GameHudState) -> Unit
) : GLSurfaceView.Renderer {

    private data class ObstacleEntity(
        var x: Float,
        var y: Float,
        var z: Float,
        val type: ObstacleType,
        val baseX: Float,
        val phaseOffset: Float,
        var passed: Boolean = false
    )

    private data class PickupEntity(
        var x: Float,
        var y: Float,
        var z: Float,
        val type: PickupType,
        val phaseOffset: Float,
        var collected: Boolean = false
    )

    private data class Particle(
        var x: Float,
        var y: Float,
        var z: Float,
        var vx: Float,
        var vy: Float,
        var vz: Float,
        var life: Float,
        val maxLife: Float,
        val scale: Float,
        val r: Float,
        val g: Float,
        val b: Float
    )

    private data class SceneryPillar(
        var x: Float,
        var y: Float,
        var z: Float,
        val height: Float,
        val isLeft: Boolean
    )

    private data class StarPoint(
        var x: Float,
        var y: Float,
        var z: Float,
        val scale: Float
    )

    private lateinit var shader: ShaderProgram
    private lateinit var starfighterMesh: Mesh3D
    private lateinit var trackMesh: Mesh3D
    private lateinit var cubeMesh: Mesh3D
    private lateinit var crystalMesh: Mesh3D
    private lateinit var boostPadMesh: Mesh3D
    private lateinit var starfieldMesh: Mesh3D

    private val projectionMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)

    // Synchronized game state
    private val lock = Any()
    private var hudState = GameHudState()

    private var playerX = 0f
    private var targetPlayerX = 0f
    private var playerY = 0.55f
    private var playerVy = 0f
    private var isGrounded = true
    private var rollAngle = 0f
    private var pitchAngle = 0f

    private var trackOffsetZ = 0f
    private var starOffsetZ = 0f
    private var worldTime = 0f
    private var distanceScoreAcc = 0f
    private var spawnTimer = 0f
    private var cameraShake = 0f
    private var exhaustTimer = 0f
    private var lastFrameNanos = 0L
    private var hudSyncTimer = 0f

    private val obstacles = ArrayList<ObstacleEntity>(32)
    private val pickups = ArrayList<PickupEntity>(32)
    private val particles = ArrayList<Particle>(128)
    private val sceneryPillars = ArrayList<SceneryPillar>(16)

    private var buttonSteerDir = 0 // -1 left, 0 none, +1 right

    companion object {
        private const val TRACK_HALF_WIDTH = 3.55f
        private const val SEGMENT_LEN = 8.0f
        private const val SEGMENT_COUNT = 12
        private const val STAR_SPAN_Z = 120f
        private const val GRAVITY = -30f
        private const val JUMP_VELOCITY = 11.8f
        private const val BASE_Y = 0.55f
        private const val SPAWN_Z = -100f
    }

    init {
        initEnvironment()
    }

    private fun initEnvironment() {
        sceneryPillars.clear()
        for (i in 0 until 12) {
            val isLeft = i % 2 == 0
            val sideX = if (isLeft) -7.2f - Random.nextFloat() * 5.5f else 7.2f + Random.nextFloat() * 5.5f
            sceneryPillars.add(
                SceneryPillar(
                    x = sideX,
                    y = 0f,
                    z = -i * 9.0f + 6f,
                    height = 4f + Random.nextFloat() * 10f,
                    isLeft = isLeft
                )
            )
        }
    }

    fun updatePreferences(
        controlMode: com.example.game.model.ControlMode,
        soundEnabled: Boolean,
        shipStyle: ShipStyle
    ) {
        synchronized(lock) {
            hudState = hudState.copy(
                controlMode = controlMode,
                soundEnabled = soundEnabled,
                shipStyle = shipStyle
            )
            soundPlayer.enabled = soundEnabled
        }
    }

    fun startNewGame() {
        synchronized(lock) {
            obstacles.clear()
            pickups.clear()
            particles.clear()
            playerX = 0f
            targetPlayerX = 0f
            playerY = BASE_Y
            playerVy = 0f
            isGrounded = true
            rollAngle = 0f
            pitchAngle = 0f
            distanceScoreAcc = 0f
            spawnTimer = 0.4f
            cameraShake = 0f
            buttonSteerDir = 0
            hudState = hudState.copy(
                phase = GamePhase.PLAYING,
                score = 0,
                crystals = 0,
                combo = 1,
                wave = 1,
                speedKmh = 180,
                hasShield = false,
                boostRemainingSec = 0f
            )
            onHudUpdate(hudState)
        }
    }

    fun pauseGame() {
        synchronized(lock) {
            if (hudState.phase == GamePhase.PLAYING) {
                buttonSteerDir = 0
                hudState = hudState.copy(phase = GamePhase.PAUSED)
                onHudUpdate(hudState)
            }
        }
    }

    fun resumeGame() {
        synchronized(lock) {
            if (hudState.phase == GamePhase.PAUSED) {
                lastFrameNanos = System.nanoTime()
                hudState = hudState.copy(phase = GamePhase.PLAYING)
                onHudUpdate(hudState)
            }
        }
    }

    fun returnToMenu() {
        synchronized(lock) {
            obstacles.clear()
            pickups.clear()
            particles.clear()
            playerX = 0f
            targetPlayerX = 0f
            playerY = BASE_Y
            playerVy = 0f
            isGrounded = true
            rollAngle = 0f
            pitchAngle = 0f
            buttonSteerDir = 0
            hudState = hudState.copy(
                phase = GamePhase.MENU,
                hasShield = false,
                boostRemainingSec = 0f
            )
            onHudUpdate(hudState)
        }
    }

    fun steerByDragDelta(normalizedDeltaX: Float) {
        synchronized(lock) {
            if (hudState.phase != GamePhase.PLAYING) return
            targetPlayerX = (targetPlayerX + normalizedDeltaX * 7.8f)
                .coerceIn(-TRACK_HALF_WIDTH + 0.6f, TRACK_HALF_WIDTH - 0.6f)
        }
    }

    fun setButtonSteer(direction: Int) {
        synchronized(lock) {
            buttonSteerDir = direction.coerceIn(-1, 1)
        }
    }

    fun triggerJump() {
        synchronized(lock) {
            if (hudState.phase == GamePhase.PLAYING && isGrounded) {
                playerVy = JUMP_VELOCITY
                isGrounded = false
                soundPlayer.playJump()
                spawnBurst(playerX, playerY - 0.1f, 0.3f, 8, 0.1f, 0.9f, 1.0f)
            }
        }
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glClearColor(0.024f, 0.039f, 0.118f, 1.0f) // #060A1E deep space
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)

        shader = ShaderProgram()
        starfighterMesh = Mesh3D.createStarfighter()
        trackMesh = Mesh3D.createTrackSegment(halfWidth = 4.2f, segmentLength = SEGMENT_LEN)
        cubeMesh = Mesh3D.createBox(1f, 1f, 1f)
        crystalMesh = Mesh3D.createOctahedron(1f, 1f, 1f)
        boostPadMesh = Mesh3D.createBoostPad()
        starfieldMesh = Mesh3D.createStarfieldCluster(count = 36, spanZ = STAR_SPAN_Z)
        lastFrameNanos = System.nanoTime()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES20.glViewport(0, 0, width, height)
        val aspect = width.toFloat() / height.coerceAtLeast(1).toFloat()
        Matrix.perspectiveM(projectionMatrix, 0, 56f, aspect, 0.4f, 145f)
    }

    override fun onDrawFrame(gl: GL10?) {
        val now = System.nanoTime()
        val dt = if (lastFrameNanos == 0L) 0.016f else ((now - lastFrameNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
        lastFrameNanos = now

        val snapshot: GameHudState
        synchronized(lock) {
            updateSimulation(dt)
            snapshot = hudState
        }

        renderScene(snapshot)
    }

    private fun updateSimulation(dt: Float) {
        worldTime += dt

        if (hudState.phase == GamePhase.MENU) {
            // Smooth idle animation in menu
            trackOffsetZ = (trackOffsetZ + 12f * dt) % SEGMENT_LEN
            updateScenery(12f * dt)
            return
        }

        if (hudState.phase != GamePhase.PLAYING) {
            // Still animate residual crash particles gently
            updateParticles(dt)
            if (cameraShake > 0f) cameraShake = (cameraShake - dt * 2.5f).coerceAtLeast(0f)
            return
        }

        // Boost timer
        var boostLeft = hudState.boostRemainingSec
        if (boostLeft > 0f) {
            boostLeft = (boostLeft - dt).coerceAtLeast(0f)
        }

        // Progressive wave & speed scaling
        val wave = 1 + (hudState.score / 450)
        val baseSpeed = (24f + (wave - 1) * 2.8f).coerceAtMost(48f)
        val currentSpeed = if (boostLeft > 0f) baseSpeed * 1.48f else baseSpeed
        val speedKmh = (currentSpeed * 7.5f).toInt()

        // Button steering integration
        if (buttonSteerDir != 0) {
            targetPlayerX = (targetPlayerX + buttonSteerDir * 6.8f * dt)
                .coerceIn(-TRACK_HALF_WIDTH + 0.6f, TRACK_HALF_WIDTH - 0.6f)
        }

        val prevX = playerX
        playerX += (targetPlayerX - playerX) * (12f * dt).coerceAtMost(1f)
        val lateralVel = (playerX - prevX) / dt
        val targetRoll = (-lateralVel * 4.5f).coerceIn(-38f, 38f)
        rollAngle += (targetRoll - rollAngle) * (10f * dt).coerceAtMost(1f)

        // Jump physics
        if (!isGrounded) {
            playerVy += GRAVITY * dt
            playerY += playerVy * dt
            if (playerY <= BASE_Y) {
                playerY = BASE_Y
                playerVy = 0f
                isGrounded = true
            }
        }
        val targetPitch = if (isGrounded) 0f else (playerVy * 2.4f).coerceIn(-18f, 22f)
        pitchAngle += (targetPitch - pitchAngle) * (10f * dt).coerceAtMost(1f)

        // Move world toward player
        val dz = currentSpeed * dt
        trackOffsetZ = (trackOffsetZ + dz) % SEGMENT_LEN
        updateScenery(dz)

        // Exhaust trail particles
        exhaustTimer += dt
        if (exhaustTimer >= 0.03f) {
            exhaustTimer = 0f
            val r = if (boostLeft > 0f) 1.0f else hudState.shipStyle.accentR
            val g = if (boostLeft > 0f) 0.9f else hudState.shipStyle.accentG
            val b = if (boostLeft > 0f) 0.25f else hudState.shipStyle.accentB
            particles.add(
                Particle(
                    x = playerX + (Random.nextFloat() - 0.5f) * 0.42f,
                    y = playerY - 0.04f,
                    z = 1.05f,
                    vx = (Random.nextFloat() - 0.5f) * 0.6f,
                    vy = (Random.nextFloat() - 0.5f) * 0.4f,
                    vz = 9f + Random.nextFloat() * 4f,
                    life = 0.28f,
                    maxLife = 0.28f,
                    scale = if (boostLeft > 0f) 0.22f else 0.14f,
                    r = r, g = g, b = b
                )
            )
        }

        // Spawn obstacles & pickups
        spawnTimer -= dt
        if (spawnTimer <= 0f) {
            spawnWaveChunk(wave)
            spawnTimer = (0.95f - wave * 0.045f).coerceAtLeast(0.42f)
        }

        // Update obstacles & check collisions
        var scoreAdd = 0
        var crystalsCount = hudState.crystals
        var combo = hudState.combo
        var hasShield = hudState.hasShield
        var crashed = false

        val obsIter = obstacles.iterator()
        while (obsIter.hasNext()) {
            val obs = obsIter.next()
            obs.z += dz
            if (obs.type == ObstacleType.MOVING_DRONE) {
                obs.x = obs.baseX + sin(worldTime * 2.6f + obs.phaseOffset) * 1.45f
                obs.x = obs.x.coerceIn(-TRACK_HALF_WIDTH + 0.7f, TRACK_HALF_WIDTH - 0.7f)
            }

            if (!obs.passed && obs.z > 1.4f) {
                obs.passed = true
                scoreAdd += 10 * combo
            }

            // AABB collision check around player (player is at x=playerX, y=playerY, z=0)
            val obsHalfW = if (obs.type == ObstacleType.LOW_BARRIER) 1.35f else 0.72f
            val obsTopY = if (obs.type == ObstacleType.LOW_BARRIER) 0.85f else 2.0f
            if (abs(obs.z - 0f) < 0.95f &&
                abs(obs.x - playerX) < (obsHalfW + 0.58f) &&
                playerY < obsTopY
            ) {
                if (boostLeft > 0f) {
                    // Smash right through obstacle during hyper-boost!
                    scoreAdd += 50
                    cameraShake = 0.25f
                    spawnBurst(obs.x, 1.0f, obs.z, 18, 1.0f, 0.35f, 0.2f)
                    obsIter.remove()
                    continue
                } else if (hasShield) {
                    hasShield = false
                    cameraShake = 0.45f
                    soundPlayer.playShieldBreak()
                    spawnBurst(playerX, playerY, 0f, 22, 0.2f, 1.0f, 0.55f)
                    obsIter.remove()
                    continue
                } else {
                    crashed = true
                    cameraShake = 0.75f
                    soundPlayer.playCrash()
                    spawnBurst(playerX, playerY, 0f, 36, 1.0f, 0.32f, 0.15f)
                    break
                }
            }

            if (obs.z > 10f) {
                obsIter.remove()
            }
        }

        // Update pickups
        val pickIter = pickups.iterator()
        while (pickIter.hasNext()) {
            val pick = pickIter.next()
            pick.z += dz
            if (!pick.collected &&
                abs(pick.z - 0f) < 1.15f &&
                abs(pick.x - playerX) < 1.05f &&
                abs(pick.y - playerY) < 1.25f
            ) {
                pick.collected = true
                when (pick.type) {
                    PickupType.CRYSTAL -> {
                        crystalsCount += 1
                        combo = (combo + 1).coerceAtMost(8)
                        scoreAdd += 35 * combo
                        soundPlayer.playCrystal()
                        spawnBurst(pick.x, pick.y, pick.z, 12, 0.12f, 0.95f, 1.0f)
                    }
                    PickupType.SHIELD_ORB -> {
                        hasShield = true
                        scoreAdd += 60
                        soundPlayer.playShield()
                        spawnBurst(pick.x, pick.y, pick.z, 16, 0.15f, 1.0f, 0.45f)
                    }
                    PickupType.BOOST_PAD -> {
                        boostLeft = 3.5f
                        scoreAdd += 80
                        soundPlayer.playBoost()
                        spawnBurst(pick.x, pick.y, pick.z, 16, 1.0f, 0.25f, 0.9f)
                    }
                }
                pickIter.remove()
                continue
            }
            if (pick.z > 10f) {
                pickIter.remove()
            }
        }

        updateParticles(dt)
        if (cameraShake > 0f) {
            cameraShake = (cameraShake - dt * 2.2f).coerceAtLeast(0f)
        }

        // Distance score
        distanceScoreAcc += dz * 0.65f
        val distPts = distanceScoreAcc.toInt()
        if (distPts > 0) {
            distanceScoreAcc -= distPts
            scoreAdd += distPts
        }

        val newScore = hudState.score + scoreAdd
        val newBest = maxOf(hudState.sessionBest, newScore)

        hudState = hudState.copy(
            phase = if (crashed) GamePhase.GAME_OVER else GamePhase.PLAYING,
            score = newScore,
            sessionBest = newBest,
            crystals = crystalsCount,
            combo = if (crashed) 1 else combo,
            wave = wave,
            speedKmh = speedKmh,
            hasShield = hasShield,
            boostRemainingSec = boostLeft
        )

        hudSyncTimer += dt
        if (crashed || scoreAdd > 0 || hudSyncTimer >= 0.08f) {
            hudSyncTimer = 0f
            onHudUpdate(hudState)
        }
    }

    private fun updateScenery(dz: Float) {
        for (p in sceneryPillars) {
            p.z += dz
            if (p.z > 12f) {
                p.z -= 108f
            }
        }
        starOffsetZ = (starOffsetZ + dz * 0.25f) % STAR_SPAN_Z
    }

    private fun updateParticles(dt: Float) {
        val pIter = particles.iterator()
        while (pIter.hasNext()) {
            val p = pIter.next()
            p.life -= dt
            if (p.life <= 0f) {
                pIter.remove()
                continue
            }
            p.x += p.vx * dt
            p.y += p.vy * dt
            p.z += p.vz * dt
        }
    }

    private fun spawnWaveChunk(wave: Int) {
        val lanes = listOf(-2.3f, 0f, 2.3f).shuffled()
        val obsLane = lanes[0]
        val roll = Random.nextFloat()
        val type = when {
            roll < 0.42f -> ObstacleType.MONOLITH
            roll < 0.72f -> ObstacleType.LOW_BARRIER
            else -> if (wave >= 2) ObstacleType.MOVING_DRONE else ObstacleType.MONOLITH
        }
        obstacles.add(
            ObstacleEntity(
                x = if (type == ObstacleType.LOW_BARRIER) obsLane * 0.75f else obsLane,
                y = if (type == ObstacleType.LOW_BARRIER) 0.35f else 1.0f,
                z = SPAWN_Z,
                type = type,
                baseX = obsLane,
                phaseOffset = Random.nextFloat() * (2f * PI.toFloat())
            )
        )

        // Occasionally place a second monolith in another lane at higher waves
        if (wave >= 3 && Random.nextFloat() < 0.45f) {
            obstacles.add(
                ObstacleEntity(
                    x = lanes[1],
                    y = 1.0f,
                    z = SPAWN_Z - 4f,
                    type = ObstacleType.MONOLITH,
                    baseX = lanes[1],
                    phaseOffset = 0f
                )
            )
        }

        // Spawn a pickup in an open lane
        val safeLane = lanes[2]
        val pickRoll = Random.nextFloat()
        when {
            pickRoll < 0.72f -> {
                pickups.add(
                    PickupEntity(
                        x = safeLane,
                        y = 0.85f,
                        z = SPAWN_Z - 2f,
                        type = PickupType.CRYSTAL,
                        phaseOffset = Random.nextFloat() * 6f
                    )
                )
            }
            pickRoll < 0.86f -> {
                pickups.add(
                    PickupEntity(
                        x = safeLane,
                        y = 0.1f,
                        z = SPAWN_Z - 2f,
                        type = PickupType.BOOST_PAD,
                        phaseOffset = 0f
                    )
                )
            }
            else -> {
                pickups.add(
                    PickupEntity(
                        x = safeLane,
                        y = 0.9f,
                        z = SPAWN_Z - 2f,
                        type = PickupType.SHIELD_ORB,
                        phaseOffset = Random.nextFloat() * 6f
                    )
                )
            }
        }
    }

    private fun spawnBurst(x: Float, y: Float, z: Float, count: Int, r: Float, g: Float, b: Float) {
        repeat(count) {
            val angle = Random.nextFloat() * (2f * PI.toFloat())
            val speed = 2.5f + Random.nextFloat() * 6.5f
            particles.add(
                Particle(
                    x = x,
                    y = y,
                    z = z,
                    vx = cos(angle) * speed,
                    vy = (Random.nextFloat() - 0.2f) * 6f,
                    vz = sin(angle) * speed,
                    life = 0.45f + Random.nextFloat() * 0.25f,
                    maxLife = 0.7f,
                    scale = 0.14f + Random.nextFloat() * 0.16f,
                    r = r,
                    g = g,
                    b = b
                )
            )
        }
    }

    private fun renderScene(snapshot: GameHudState) {
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)
        shader.use()

        // Setup camera
        val camX: Float
        val camY: Float
        val camZ: Float
        val lookX: Float
        val lookY: Float
        val lookZ: Float

        if (snapshot.phase == GamePhase.MENU) {
            val orbitAngle = worldTime * 0.45f
            camX = sin(orbitAngle) * 3.8f
            camY = 2.3f + sin(worldTime * 0.9f) * 0.25f
            camZ = cos(orbitAngle) * 3.8f
            lookX = 0f
            lookY = 0.65f
            lookZ = 0f
        } else {
            val shakeX = if (cameraShake > 0f) (Random.nextFloat() - 0.5f) * cameraShake else 0f
            val shakeY = if (cameraShake > 0f) (Random.nextFloat() - 0.5f) * cameraShake else 0f
            val boostPullback = if (snapshot.boostRemainingSec > 0f) 0.9f else 0f
            camX = playerX * 0.65f + shakeX
            camY = 2.65f + (playerY - BASE_Y) * 0.45f + shakeY
            camZ = 5.4f + boostPullback
            lookX = playerX * 0.45f
            lookY = 0.95f + (playerY - BASE_Y) * 0.35f
            lookZ = -10f
        }

        Matrix.setLookAtM(viewMatrix, 0, camX, camY, camZ, lookX, lookY, lookZ, 0f, 1f, 0f)
        Matrix.multiplyMM(vpMatrix, 0, projectionMatrix, 0, viewMatrix, 0)

        // Shared shader uniforms
        GLES20.glUniform3f(shader.uLightDirLocation, 0.45f, 0.85f, 0.35f)
        GLES20.glUniform3f(shader.uCameraPosLocation, camX, camY, camZ)
        GLES20.glUniform3f(shader.uFogColorLocation, 0.024f, 0.039f, 0.118f)
        GLES20.glUniform1f(shader.uFogDensityLocation, 0.0115f)
        GLES20.glUniform1f(shader.uAlphaLocation, 1.0f)

        // 1. Render scrolling 3D track segments
        GLES20.glUniform1f(shader.uUseOverrideLocation, 0f)
        GLES20.glUniform1f(shader.uEmissiveLocation, 0.12f)
        for (i in 0 until SEGMENT_COUNT) {
            val segZ = 8f - i * SEGMENT_LEN + trackOffsetZ
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, 0f, 0f, segZ)
            drawMesh(trackMesh)
        }

        // 2. Render flanking cyber monolith pillars
        GLES20.glUniform1f(shader.uUseOverrideLocation, 1f)
        GLES20.glUniform1f(shader.uEmissiveLocation, 0.15f)
        for (p in sceneryPillars) {
            if (p.isLeft) {
                GLES20.glUniform3f(shader.uColorOverrideLocation, 0.08f, 0.42f, 0.88f)
            } else {
                GLES20.glUniform3f(shader.uColorOverrideLocation, 0.65f, 0.14f, 0.72f)
            }
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, p.x, p.height * 0.5f - 1.5f, p.z)
            Matrix.scaleM(modelMatrix, 0, 1.2f, p.height, 1.2f)
            drawMesh(cubeMesh)
        }

        // 3. Render batched 3D starfield (2 draw calls for seamless wraparound)
        GLES20.glUniform1f(shader.uUseOverrideLocation, 0f)
        GLES20.glUniform1f(shader.uEmissiveLocation, 0.9f)
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, 0f, 0f, starOffsetZ)
        drawMesh(starfieldMesh)
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, 0f, 0f, starOffsetZ - STAR_SPAN_Z)
        drawMesh(starfieldMesh)

        // 4. Render Player 3D Starfighter (unless crashed in GAME_OVER)
        if (snapshot.phase != GamePhase.GAME_OVER) {
            val hoverBob = if (snapshot.phase == GamePhase.MENU) sin(worldTime * 3.0f) * 0.12f else 0f
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, playerX, playerY + hoverBob, 0f)
            Matrix.rotateM(modelMatrix, 0, rollAngle, 0f, 0f, 1f)
            Matrix.rotateM(modelMatrix, 0, pitchAngle, 1f, 0f, 0f)

            // Apply chosen ship primary tint smoothly over hull
            val style = snapshot.shipStyle
            GLES20.glUniform1f(shader.uUseOverrideLocation, 0.42f)
            GLES20.glUniform3f(shader.uColorOverrideLocation, style.primaryR, style.primaryG, style.primaryB)
            GLES20.glUniform1f(shader.uEmissiveLocation, if (snapshot.boostRemainingSec > 0f) 0.45f else 0.18f)
            drawMesh(starfighterMesh)

            // Translucent 3D Energy Shield shell around ship
            if (snapshot.hasShield) {
                GLES20.glUniform1f(shader.uUseOverrideLocation, 1f)
                GLES20.glUniform3f(shader.uColorOverrideLocation, 0.15f, 1.0f, 0.58f)
                GLES20.glUniform1f(shader.uEmissiveLocation, 0.75f)
                GLES20.glUniform1f(shader.uAlphaLocation, 0.34f)
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, playerX, playerY + hoverBob, 0f)
                Matrix.rotateM(modelMatrix, 0, worldTime * 80f, 0f, 1f, 0.3f)
                Matrix.scaleM(modelMatrix, 0, 2.7f, 1.6f, 2.9f)
                drawMesh(crystalMesh)
                GLES20.glUniform1f(shader.uAlphaLocation, 1.0f)
            }
        }

        // 5. Render Obstacles
        GLES20.glUniform1f(shader.uUseOverrideLocation, 1f)
        for (obs in obstacles) {
            Matrix.setIdentityM(modelMatrix, 0)
            when (obs.type) {
                ObstacleType.MONOLITH -> {
                    GLES20.glUniform3f(shader.uColorOverrideLocation, 1.0f, 0.20f, 0.28f)
                    GLES20.glUniform1f(shader.uEmissiveLocation, 0.32f)
                    Matrix.translateM(modelMatrix, 0, obs.x, obs.y, obs.z)
                    Matrix.rotateM(modelMatrix, 0, worldTime * 55f + obs.phaseOffset * 20f, 0f, 1f, 0f)
                    Matrix.scaleM(modelMatrix, 0, 1.3f, 2.0f, 1.3f)
                }
                ObstacleType.LOW_BARRIER -> {
                    GLES20.glUniform3f(shader.uColorOverrideLocation, 1.0f, 0.52f, 0.12f)
                    GLES20.glUniform1f(shader.uEmissiveLocation, 0.45f)
                    Matrix.translateM(modelMatrix, 0, obs.x, obs.y, obs.z)
                    Matrix.scaleM(modelMatrix, 0, 2.65f, 0.65f, 0.65f)
                }
                ObstacleType.MOVING_DRONE -> {
                    GLES20.glUniform3f(shader.uColorOverrideLocation, 0.96f, 0.16f, 0.58f)
                    GLES20.glUniform1f(shader.uEmissiveLocation, 0.45f)
                    Matrix.translateM(modelMatrix, 0, obs.x, obs.y, obs.z)
                    Matrix.rotateM(modelMatrix, 0, worldTime * 120f, 0.4f, 1f, 0.2f)
                    Matrix.scaleM(modelMatrix, 0, 1.25f, 1.25f, 1.25f)
                }
            }
            drawMesh(cubeMesh)
        }

        // 6. Render Pickups
        for (pick in pickups) {
            Matrix.setIdentityM(modelMatrix, 0)
            when (pick.type) {
                PickupType.CRYSTAL -> {
                    val bob = sin(worldTime * 4f + pick.phaseOffset) * 0.16f
                    GLES20.glUniform1f(shader.uUseOverrideLocation, 1f)
                    GLES20.glUniform3f(shader.uColorOverrideLocation, 0.10f, 0.95f, 1.0f)
                    GLES20.glUniform1f(shader.uEmissiveLocation, 0.72f)
                    Matrix.translateM(modelMatrix, 0, pick.x, pick.y + bob, pick.z)
                    Matrix.rotateM(modelMatrix, 0, worldTime * 140f, 0f, 1f, 0f)
                    Matrix.scaleM(modelMatrix, 0, 0.95f, 1.05f, 0.95f)
                    drawMesh(crystalMesh)
                }
                PickupType.SHIELD_ORB -> {
                    val bob = sin(worldTime * 3.5f + pick.phaseOffset) * 0.18f
                    GLES20.glUniform1f(shader.uUseOverrideLocation, 1f)
                    GLES20.glUniform3f(shader.uColorOverrideLocation, 0.18f, 1.0f, 0.55f)
                    GLES20.glUniform1f(shader.uEmissiveLocation, 0.75f)
                    Matrix.translateM(modelMatrix, 0, pick.x, pick.y + bob, pick.z)
                    Matrix.rotateM(modelMatrix, 0, worldTime * 110f, 1f, 1f, 0f)
                    Matrix.scaleM(modelMatrix, 0, 1.05f, 1.05f, 1.05f)
                    drawMesh(crystalMesh)
                }
                PickupType.BOOST_PAD -> {
                    GLES20.glUniform1f(shader.uUseOverrideLocation, 0f)
                    GLES20.glUniform1f(shader.uEmissiveLocation, 0.65f)
                    Matrix.translateM(modelMatrix, 0, pick.x, pick.y, pick.z)
                    drawMesh(boostPadMesh)
                }
            }
        }

        // 7. Render 3D Particles
        GLES20.glUniform1f(shader.uUseOverrideLocation, 1f)
        GLES20.glUniform1f(shader.uEmissiveLocation, 0.85f)
        for (p in particles) {
            val alpha = (p.life / p.maxLife).coerceIn(0f, 1f)
            GLES20.glUniform1f(shader.uAlphaLocation, alpha)
            GLES20.glUniform3f(shader.uColorOverrideLocation, p.r, p.g, p.b)
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, p.x, p.y, p.z)
            Matrix.rotateM(modelMatrix, 0, worldTime * 220f, 1f, 1f, 0f)
            val s = p.scale * alpha
            Matrix.scaleM(modelMatrix, 0, s, s, s)
            drawMesh(cubeMesh)
        }
        GLES20.glUniform1f(shader.uAlphaLocation, 1.0f)
    }

    private fun drawMesh(mesh: Mesh3D) {
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(shader.uModelMatrixLocation, 1, false, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(shader.uMvpMatrixLocation, 1, false, mvpMatrix, 0)
        mesh.draw(shader)
    }
}
