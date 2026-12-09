package com.example.game.gl

import android.opengl.GLES20
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.sqrt

class Mesh3D(verticesData: FloatArray) {
    private val buffer: FloatBuffer
    val vertexCount: Int = verticesData.size / FLOATS_PER_VERTEX

    init {
        buffer = ByteBuffer.allocateDirect(verticesData.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
            .apply {
                put(verticesData)
                position(0)
            }
    }

    fun draw(shader: ShaderProgram) {
        val strideBytes = FLOATS_PER_VERTEX * 4

        buffer.position(0)
        GLES20.glEnableVertexAttribArray(shader.aPositionLocation)
        GLES20.glVertexAttribPointer(
            shader.aPositionLocation,
            3,
            GLES20.GL_FLOAT,
            false,
            strideBytes,
            buffer
        )

        buffer.position(3)
        GLES20.glEnableVertexAttribArray(shader.aNormalLocation)
        GLES20.glVertexAttribPointer(
            shader.aNormalLocation,
            3,
            GLES20.GL_FLOAT,
            false,
            strideBytes,
            buffer
        )

        buffer.position(6)
        GLES20.glEnableVertexAttribArray(shader.aColorLocation)
        GLES20.glVertexAttribPointer(
            shader.aColorLocation,
            3,
            GLES20.GL_FLOAT,
            false,
            strideBytes,
            buffer
        )

        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, vertexCount)
    }

    companion object {
        private const val FLOATS_PER_VERTEX = 9 // x, y, z, nx, ny, nz, r, g, b

        private class Builder {
            private val data = ArrayList<Float>(1024)

            fun addTriangle(
                ax: Float, ay: Float, az: Float,
                bx: Float, by: Float, bz: Float,
                cx: Float, cy: Float, cz: Float,
                r: Float, g: Float, b: Float
            ) {
                val ux = bx - ax
                val uy = by - ay
                val uz = bz - az
                val vx = cx - ax
                val vy = cy - ay
                val vz = cz - az

                var nx = uy * vz - uz * vy
                var ny = uz * vx - ux * vz
                var nz = ux * vy - uy * vx
                val len = sqrt(nx * nx + ny * ny + nz * nz)
                if (len > 1e-5f) {
                    nx /= len
                    ny /= len
                    nz /= len
                } else {
                    nx = 0f
                    ny = 1f
                    nz = 0f
                }

                pushVertex(ax, ay, az, nx, ny, nz, r, g, b)
                pushVertex(bx, by, bz, nx, ny, nz, r, g, b)
                pushVertex(cx, cy, cz, nx, ny, nz, r, g, b)
            }

            fun addQuad(
                ax: Float, ay: Float, az: Float,
                bx: Float, by: Float, bz: Float,
                cx: Float, cy: Float, cz: Float,
                dx: Float, dy: Float, dz: Float,
                r: Float, g: Float, b: Float
            ) {
                addTriangle(ax, ay, az, bx, by, bz, cx, cy, cz, r, g, b)
                addTriangle(ax, ay, az, cx, cy, cz, dx, dy, dz, r, g, b)
            }

            fun addBox(
                cx: Float, cy: Float, cz: Float,
                hx: Float, hy: Float, hz: Float,
                r: Float, g: Float, b: Float
            ) {
                val x0 = cx - hx; val x1 = cx + hx
                val y0 = cy - hy; val y1 = cy + hy
                val z0 = cz - hz; val z1 = cz + hz

                // Front (+Z)
                addQuad(x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, r, g, b)
                // Back (-Z)
                addQuad(x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, r * 0.85f, g * 0.85f, b * 0.85f)
                // Top (+Y)
                addQuad(x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0,
                    (r * 1.15f).coerceAtMost(1f), (g * 1.15f).coerceAtMost(1f), (b * 1.15f).coerceAtMost(1f))
                // Bottom (-Y)
                addQuad(x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, r * 0.65f, g * 0.65f, b * 0.65f)
                // Right (+X)
                addQuad(x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, r * 0.9f, g * 0.9f, b * 0.9f)
                // Left (-X)
                addQuad(x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, r * 0.9f, g * 0.9f, b * 0.9f)
            }

            private fun pushVertex(
                x: Float, y: Float, z: Float,
                nx: Float, ny: Float, nz: Float,
                r: Float, g: Float, b: Float
            ) {
                data.add(x); data.add(y); data.add(z)
                data.add(nx); data.add(ny); data.add(nz)
                data.add(r); data.add(g); data.add(b)
            }

            fun build(): Mesh3D = Mesh3D(data.toFloatArray())
        }

        fun createBox(r: Float, g: Float, b: Float): Mesh3D {
            val builder = Builder()
            builder.addBox(0f, 0f, 0f, 0.5f, 0.5f, 0.5f, r, g, b)
            return builder.build()
        }

        fun createOctahedron(r: Float, g: Float, b: Float): Mesh3D {
            val builder = Builder()
            val top = floatArrayOf(0f, 0.72f, 0f)
            val bot = floatArrayOf(0f, -0.72f, 0f)
            val px = floatArrayOf(0.48f, 0f, 0f)
            val nx = floatArrayOf(-0.48f, 0f, 0f)
            val pz = floatArrayOf(0f, 0f, 0.48f)
            val nz = floatArrayOf(0f, 0f, -0.48f)

            val topTintR = (r * 1.15f).coerceAtMost(1f)
            val topTintG = (g * 1.15f).coerceAtMost(1f)
            val topTintB = (b * 1.15f).coerceAtMost(1f)

            // Upper 4 faces
            builder.addTriangle(top[0], top[1], top[2], pz[0], pz[1], pz[2], px[0], px[1], px[2], topTintR, topTintG, topTintB)
            builder.addTriangle(top[0], top[1], top[2], px[0], px[1], px[2], nz[0], nz[1], nz[2], r, g, b)
            builder.addTriangle(top[0], top[1], top[2], nz[0], nz[1], nz[2], nx[0], nx[1], nx[2], topTintR, topTintG, topTintB)
            builder.addTriangle(top[0], top[1], top[2], nx[0], nx[1], nx[2], pz[0], pz[1], pz[2], r, g, b)

            // Lower 4 faces
            builder.addTriangle(bot[0], bot[1], bot[2], px[0], px[1], px[2], pz[0], pz[1], pz[2], r * 0.8f, g * 0.8f, b * 0.8f)
            builder.addTriangle(bot[0], bot[1], bot[2], nz[0], nz[1], nz[2], px[0], px[1], px[2], r * 0.7f, g * 0.7f, b * 0.7f)
            builder.addTriangle(bot[0], bot[1], bot[2], nx[0], nx[1], nx[2], nz[0], nz[1], nz[2], r * 0.8f, g * 0.8f, b * 0.8f)
            builder.addTriangle(bot[0], bot[1], bot[2], pz[0], pz[1], pz[2], nx[0], nx[1], nx[2], r * 0.7f, g * 0.7f, b * 0.7f)

            return builder.build()
        }

        fun createStarfighter(): Mesh3D {
            val builder = Builder()
            // Main fuselage (white-silver metallic base, tinted dynamically via color override or vertex colors)
            val hullR = 0.88f; val hullG = 0.92f; val hullB = 0.98f
            val darkR = 0.22f; val darkG = 0.26f; val darkB = 0.36f
            val glassR = 0.10f; val glassG = 0.85f; val glassB = 1.0f
            val wingAccentR = 0.95f; val wingAccentG = 0.20f; val wingAccentB = 0.65f

            // Nose cone (-Z is forward!)
            val noseZ = -1.25f
            val midZ = 0.25f
            val tailZ = 0.95f
            val w = 0.34f
            val hTop = 0.22f
            val hBot = -0.14f

            // Nose pyramid (4 sides pointing to -Z)
            builder.addTriangle(0f, 0.02f, noseZ, -w, hTop * 0.7f, -0.1f, w, hTop * 0.7f, -0.1f, hullR, hullG, hullB)
            builder.addTriangle(0f, 0.02f, noseZ, w, hTop * 0.7f, -0.1f, w * 0.85f, hBot, -0.1f, hullR * 0.85f, hullG * 0.85f, hullB * 0.85f)
            builder.addTriangle(0f, 0.02f, noseZ, w * 0.85f, hBot, -0.1f, -w * 0.85f, hBot, -0.1f, darkR, darkG, darkB)
            builder.addTriangle(0f, 0.02f, noseZ, -w * 0.85f, hBot, -0.1f, -w, hTop * 0.7f, -0.1f, hullR * 0.85f, hullG * 0.85f, hullB * 0.85f)

            // Main body box
            builder.addBox(0f, 0.04f, 0.42f, 0.34f, 0.16f, 0.55f, hullR * 0.92f, hullG * 0.92f, hullB * 0.95f)

            // Cockpit canopy
            builder.addBox(0f, 0.24f, 0.05f, 0.19f, 0.12f, 0.34f, glassR, glassG, glassB)

            // Left swept delta wing
            builder.addTriangle(-0.32f, 0.02f, -0.10f, -1.18f, -0.04f, 0.72f, -0.32f, 0.02f, 0.86f, hullR * 0.86f, hullG * 0.90f, hullB * 0.96f)
            builder.addTriangle(-0.32f, -0.04f, -0.10f, -0.32f, -0.04f, 0.86f, -1.18f, -0.04f, 0.72f, darkR, darkG, darkB)
            // Left wingtip neon fin
            builder.addBox(-1.14f, 0.06f, 0.70f, 0.05f, 0.16f, 0.22f, wingAccentR, wingAccentG, wingAccentB)

            // Right swept delta wing
            builder.addTriangle(0.32f, 0.02f, -0.10f, 0.32f, 0.02f, 0.86f, 1.18f, -0.04f, 0.72f, hullR * 0.86f, hullG * 0.90f, hullB * 0.96f)
            builder.addTriangle(0.32f, -0.04f, -0.10f, 1.18f, -0.04f, 0.72f, 0.32f, -0.04f, 0.86f, darkR, darkG, darkB)
            // Right wingtip neon fin
            builder.addBox(1.14f, 0.06f, 0.70f, 0.05f, 0.16f, 0.22f, wingAccentR, wingAccentG, wingAccentB)

            // Twin vertical tail stabilizers
            builder.addBox(-0.24f, 0.28f, 0.74f, 0.04f, 0.20f, 0.22f, darkR, darkG, darkB)
            builder.addBox(0.24f, 0.28f, 0.74f, 0.04f, 0.20f, 0.22f, darkR, darkG, darkB)

            // Twin engine pods at tailZ
            builder.addBox(-0.20f, 0.02f, tailZ, 0.12f, 0.11f, 0.16f, darkR, darkG, darkB)
            builder.addBox(0.20f, 0.02f, tailZ, 0.12f, 0.11f, 0.16f, darkR, darkG, darkB)

            return builder.build()
        }

        fun createTrackSegment(halfWidth: Float = 4.2f, segmentLength: Float = 8.0f): Mesh3D {
            val builder = Builder()
            val hz = segmentLength * 0.5f

            // Main dark cybernetic road deck
            builder.addQuad(
                -halfWidth, 0f, hz,
                halfWidth, 0f, hz,
                halfWidth, 0f, -hz,
                -halfWidth, 0f, -hz,
                0.06f, 0.08f, 0.18f
            )

            // Subtle inner lane glow strips
            val lanePositions = floatArrayOf(-1.45f, 1.45f)
            for (lx in lanePositions) {
                builder.addBox(lx, 0.015f, 0f, 0.045f, 0.015f, hz * 0.55f, 0.10f, 0.65f, 0.95f)
            }

            // Neon side guardrails (left & right)
            builder.addBox(-halfWidth - 0.12f, 0.16f, 0f, 0.12f, 0.16f, hz, 0.06f, 0.90f, 1.0f)
            builder.addBox(halfWidth + 0.12f, 0.16f, 0f, 0.12f, 0.16f, hz, 0.95f, 0.18f, 0.72f)

            // Cross grid strip at segment boundary
            builder.addBox(0f, 0.012f, -hz + 0.08f, halfWidth, 0.012f, 0.06f, 0.18f, 0.28f, 0.55f)

            return builder.build()
        }

        fun createBoostPad(): Mesh3D {
            val builder = Builder()
            builder.addBox(0f, 0.04f, 0f, 0.85f, 0.04f, 1.35f, 0.98f, 0.22f, 0.88f)
            builder.addBox(0f, 0.08f, -0.35f, 0.55f, 0.03f, 0.22f, 1.0f, 0.92f, 0.25f)
            builder.addBox(0f, 0.08f, 0.35f, 0.55f, 0.03f, 0.22f, 1.0f, 0.92f, 0.25f)
            return builder.build()
        }

        fun createStarfieldCluster(count: Int = 36, spanZ: Float = 120f): Mesh3D {
            val builder = Builder()
            val rng = kotlin.random.Random(42)
            repeat(count) {
                val x = (rng.nextFloat() - 0.5f) * 64f
                val y = 4f + rng.nextFloat() * 24f
                val z = -rng.nextFloat() * spanZ
                val s = 0.14f + rng.nextFloat() * 0.20f
                builder.addBox(x, y, z, s, s, s, 0.82f, 0.94f, 1.0f)
            }
            return builder.build()
        }
    }
}
