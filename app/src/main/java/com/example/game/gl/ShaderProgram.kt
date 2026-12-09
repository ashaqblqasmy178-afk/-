package com.example.game.gl

import android.opengl.GLES20

class ShaderProgram {
    val programId: Int

    val aPositionLocation: Int
    val aNormalLocation: Int
    val aColorLocation: Int

    val uMvpMatrixLocation: Int
    val uModelMatrixLocation: Int
    val uLightDirLocation: Int
    val uCameraPosLocation: Int
    val uEmissiveLocation: Int
    val uAlphaLocation: Int
    val uColorOverrideLocation: Int
    val uUseOverrideLocation: Int
    val uFogColorLocation: Int
    val uFogDensityLocation: Int

    init {
        val vertexShader = compileShader(GLES20.GL_VERTEX_SHADER, VERTEX_SHADER)
        val fragmentShader = compileShader(GLES20.GL_FRAGMENT_SHADER, FRAGMENT_SHADER)
        programId = GLES20.glCreateProgram().also { prog ->
            GLES20.glAttachShader(prog, vertexShader)
            GLES20.glAttachShader(prog, fragmentShader)
            GLES20.glLinkProgram(prog)
            val status = IntArray(1)
            GLES20.glGetProgramiv(prog, GLES20.GL_LINK_STATUS, status, 0)
            if (status[0] == 0) {
                val log = GLES20.glGetProgramInfoLog(prog)
                GLES20.glDeleteProgram(prog)
                throw RuntimeException("Failed to link OpenGL program: $log")
            }
        }
        GLES20.glDeleteShader(vertexShader)
        GLES20.glDeleteShader(fragmentShader)

        aPositionLocation = GLES20.glGetAttribLocation(programId, "aPosition")
        aNormalLocation = GLES20.glGetAttribLocation(programId, "aNormal")
        aColorLocation = GLES20.glGetAttribLocation(programId, "aColor")

        uMvpMatrixLocation = GLES20.glGetUniformLocation(programId, "uMvpMatrix")
        uModelMatrixLocation = GLES20.glGetUniformLocation(programId, "uModelMatrix")
        uLightDirLocation = GLES20.glGetUniformLocation(programId, "uLightDir")
        uCameraPosLocation = GLES20.glGetUniformLocation(programId, "uCameraPos")
        uEmissiveLocation = GLES20.glGetUniformLocation(programId, "uEmissive")
        uAlphaLocation = GLES20.glGetUniformLocation(programId, "uAlpha")
        uColorOverrideLocation = GLES20.glGetUniformLocation(programId, "uColorOverride")
        uUseOverrideLocation = GLES20.glGetUniformLocation(programId, "uUseOverride")
        uFogColorLocation = GLES20.glGetUniformLocation(programId, "uFogColor")
        uFogDensityLocation = GLES20.glGetUniformLocation(programId, "uFogDensity")
    }

    fun use() {
        GLES20.glUseProgram(programId)
    }

    private fun compileShader(type: Int, source: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, source)
        GLES20.glCompileShader(shader)
        val compiled = IntArray(1)
        GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, compiled, 0)
        if (compiled[0] == 0) {
            val log = GLES20.glGetShaderInfoLog(shader)
            GLES20.glDeleteShader(shader)
            throw RuntimeException("Shader compile error: $log")
        }
        return shader
    }

    companion object {
        private const val VERTEX_SHADER = """
            uniform mat4 uMvpMatrix;
            uniform mat4 uModelMatrix;

            attribute vec3 aPosition;
            attribute vec3 aNormal;
            attribute vec3 aColor;

            varying vec3 vWorldPos;
            varying vec3 vWorldNormal;
            varying vec3 vColor;

            void main() {
                vec4 worldPos = uModelMatrix * vec4(aPosition, 1.0);
                vWorldPos = worldPos.xyz;
                vWorldNormal = normalize((uModelMatrix * vec4(aNormal, 0.0)).xyz);
                vColor = aColor;
                gl_Position = uMvpMatrix * vec4(aPosition, 1.0);
            }
        """

        private const val FRAGMENT_SHADER = """
            precision mediump float;

            uniform vec3 uLightDir;
            uniform vec3 uCameraPos;
            uniform float uEmissive;
            uniform float uAlpha;
            uniform vec3 uColorOverride;
            uniform float uUseOverride;
            uniform vec3 uFogColor;
            uniform float uFogDensity;

            varying vec3 vWorldPos;
            varying vec3 vWorldNormal;
            varying vec3 vColor;

            void main() {
                vec3 baseColor = mix(vColor, uColorOverride, uUseOverride);
                vec3 norm = normalize(vWorldNormal);
                vec3 lightDir = normalize(uLightDir);
                vec3 viewDir = normalize(uCameraPos - vWorldPos);

                float diff = max(dot(norm, lightDir), 0.0);
                vec3 halfDir = normalize(lightDir + viewDir);
                float spec = pow(max(dot(norm, halfDir), 0.0), 24.0) * 0.45;
                float rim = pow(1.0 - max(dot(norm, viewDir), 0.0), 2.5) * 0.35;

                vec3 litColor = baseColor * (0.38 + 0.65 * diff + uEmissive) + vec3(spec + rim * 0.6);

                float dist = length(uCameraPos - vWorldPos);
                float fogFactor = clamp(exp(-pow(dist * uFogDensity, 2.0)), 0.0, 1.0);
                vec3 finalColor = mix(uFogColor, litColor, fogFactor);

                gl_FragColor = vec4(finalColor, uAlpha);
            }
        """
    }
}
