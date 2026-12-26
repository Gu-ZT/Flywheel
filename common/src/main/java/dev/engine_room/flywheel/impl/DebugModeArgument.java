package dev.engine_room.flywheel.impl;

import java.util.Arrays;
import java.util.Collection;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;

import dev.engine_room.flywheel.backend.engine.uniform.DebugMode;
import net.minecraft.network.chat.Component;

public class DebugModeArgument implements ArgumentType<DebugMode> {
	public static final DebugModeArgument INSTANCE = new DebugModeArgument();

	private static final DynamicCommandExceptionType ERROR_INVALID_VALUE = new DynamicCommandExceptionType(
			arg -> Component.translatable("argument.enum.invalid", arg)
	);

	@Override
	public DebugMode parse(StringReader reader) throws CommandSyntaxException {
		String name = reader.readUnquotedString();
		for (DebugMode mode : DebugMode.values()) {
			if (mode.getSerializedName().equals(name)) {
				return mode;
			}
		}
		throw ERROR_INVALID_VALUE.createWithContext(reader, name);
	}

	@Override
	public <S> CompletableFuture<Suggestions> listSuggestions(CommandContext<S> context, SuggestionsBuilder builder) {
		String input = builder.getRemaining().toLowerCase(Locale.ROOT);
		for (DebugMode mode : DebugMode.values()) {
			String name = mode.getSerializedName();
			if (name.contains(input)) {
				builder.suggest(name);
			}
		}
		return builder.buildFuture();
	}

	@Override
	public Collection<String> getExamples() {
		return Arrays.stream(DebugMode.values()).map(DebugMode::getSerializedName).toList();
	}
}
