package dev.neko.frostfall.compat;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.neko.frostfall.gfx.Quads.Layer;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

/** One render pipeline per shader layer. */
final class Pipes {
	private static final Map<Layer, RenderPipeline> ALL = new EnumMap<>(Layer.class);

	static {
		for (Layer layer : Layer.values()) {
			String name = layer.name().toLowerCase();
			var builder = RenderPipeline.builder(RenderPipelines.MATRICES_PROJECTION_SNIPPET)
				.withLocation(id("pipeline/" + name))
				.withVertexShader(id("core/quad"))
				.withFragmentShader(id("core/" + name))
				.withBlend(BlendFunction.TRANSLUCENT)
				.withVertexFormat(DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS)
				.withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
				.withDepthWrite(false)
				.withCull(false);
			if (layer == Layer.UI || layer == Layer.GLASS) builder.withSampler("Sampler0");
			ALL.put(layer, builder.build());
		}
	}

	private Pipes() {
	}

	static RenderPipeline get(Layer layer) {
		return ALL.get(layer);
	}

	static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath("frostfall", path);
	}
}
