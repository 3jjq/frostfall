package dev.neko.frostfall.compat;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import dev.neko.frostfall.gfx.Quads.Layer;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.resources.Identifier;

/** One render pipeline per shader layer. */
final class Pipes {
	private static final Map<Layer, GuiPipeline> ALL = new EnumMap<>(Layer.class);

	static {
		for (Layer layer : Layer.values()) {
			String name = layer.name().toLowerCase();
			var builder = RenderPipeline.builder(RenderPipelines.GLOBALS_SNIPPET)
				.withLocation(id("pipeline/" + name))
				.withVertexShader(id("core/quad"))
				.withFragmentShader(id("core/" + name))
				.withBindGroupLayout(BindGroupLayouts.PROJECTION)
				.withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
				.withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
				.withVertexBinding(0, DefaultVertexFormat.ENTITY)
				.withPrimitiveTopology(PrimitiveTopology.QUADS)
				.withCull(false);
			if (layer == Layer.UI || layer == Layer.GLASS) builder.withBindGroupLayout(BindGroupLayouts.SAMPLER0);
			RenderPipeline pipeline = builder.build();
			ALL.put(layer, GuiPipeline.of(() -> pipeline));
		}
	}

	private Pipes() {
	}

	static GuiPipeline get(Layer layer) {
		return ALL.get(layer);
	}

	static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath("frostfall", path);
	}
}
