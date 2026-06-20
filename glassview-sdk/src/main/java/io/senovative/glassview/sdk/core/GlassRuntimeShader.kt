package io.senovative.glassview.sdk.core

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import androidx.annotation.RequiresApi

/** Compiled once per glass surface and reused while its uniforms animate. */
@RequiresApi(33)
internal class GlassRuntimeShader {
    private val shader = RuntimeShader(SOURCE)
    private var cachedBlurRadius = Float.NaN
    private var cachedEffect: RenderEffect? = null

    fun renderEffect(
        width: Float,
        height: Float,
        cornerRadius: Float,
        blurRadius: Float,
        refraction: Float,
        touchX: Float,
        touchY: Float,
        rippleProgress: Float,
        rippleStrength: Float,
        maxDisplacement: Float,
    ): RenderEffect {
        shader.setFloatUniform("size", width.coerceAtLeast(1f), height.coerceAtLeast(1f))
        shader.setFloatUniform("cornerRadius", cornerRadius.coerceAtLeast(0f))
        shader.setFloatUniform("refraction", refraction.coerceIn(0f, 1f))
        shader.setFloatUniform("touch", touchX, touchY)
        shader.setFloatUniform("rippleProgress", rippleProgress.coerceIn(0f, 1f))
        shader.setFloatUniform("rippleStrength", rippleStrength.coerceIn(0f, 1f))
        shader.setFloatUniform("maxDisplacement", maxDisplacement.coerceAtLeast(0f))

        if (cachedEffect == null || cachedBlurRadius != blurRadius) {
            val displacement = RenderEffect.createRuntimeShaderEffect(shader, "content")
            cachedEffect = if (blurRadius > 0f) {
                val blur = RenderEffect.createBlurEffect(
                    blurRadius,
                    blurRadius,
                    // CLAMP, not DECAL: the backdrop layer is only as large as the surface, so at
                    // the edge a DECAL blur averages against transparent pixels and darkens into a
                    // fringe (the horizontal line at the bar's bottom). CLAMP repeats the edge
                    // pixel instead, keeping the blur even to the border.
                    Shader.TileMode.CLAMP,
                )
                RenderEffect.createChainEffect(displacement, blur)
            } else {
                displacement
            }
            cachedBlurRadius = blurRadius
        }
        return checkNotNull(cachedEffect)
    }

    private companion object {
        const val SOURCE = """
            uniform shader content;
            uniform float2 size;
            uniform float cornerRadius;
            uniform float refraction;
            uniform float2 touch;
            uniform float rippleProgress;
            uniform float rippleStrength;
            uniform float maxDisplacement;

            float roundedRectSdf(float2 p, float2 halfSize, float radius) {
                float2 q = abs(p) - halfSize + radius;
                return min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - radius;
            }

            half4 main(float2 coord) {
                float2 center = size * 0.5;
                float safeRadius = max(cornerRadius, 1.0);
                float signedDistance = roundedRectSdf(coord - center, center, safeRadius);
                float insideDistance = max(-signedDistance, 0.0);
                float edge = 1.0 - smoothstep(0.0, min(safeRadius * 0.8, 28.0), insideDistance);

                float2 fromCenter = coord - center;
                float2 edgeNormal = fromCenter / max(length(fromCenter), 0.001);
                float2 displacement = edgeNormal * edge * refraction * maxDisplacement;

                float2 fromTouch = coord - touch;
                float touchDistance = length(fromTouch);
                float2 rippleNormal = fromTouch / max(touchDistance, 0.001);
                float waveRadius = rippleProgress * max(size.x, size.y) * 0.9;
                float envelope = exp(-abs(touchDistance - waveRadius) * 0.075);
                float wave = sin((touchDistance - waveRadius) * 0.22);
                displacement += rippleNormal * wave * envelope * (1.0 - rippleProgress)
                    * rippleStrength * maxDisplacement;

                // Sample *inward* (coord - displacement): the edge normal points outward, so
                // coord + displacement would read past the content and the chained blur (CLAMP)
                // would just repeat the edge, smearing it into a visible line along the bottom.
                // Pulling inward keeps the read inside the surface and reads like glass-edge
                // lensing. Clamp as a final guard so a corner can never sample out of bounds.
                float2 sampleCoord = clamp(coord - displacement, float2(0.0), size);
                half4 color = content.eval(sampleCoord);
                float rim = edge * refraction * 0.14;
                color.rgb += half3(rim);
                return color;
            }
        """
    }
}
