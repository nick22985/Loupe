package com.nick22985.forensics.core.commands;

import com.nick22985.forensics.api.Forensics;
import com.nick22985.forensics.api.util.ForensicsCommandUtil;
import com.nick22985.forensics.core.CalcException;
import com.nick22985.forensics.core.Calculator;
import com.nick22985.lib.command.ArgSpec;
import com.nick22985.lib.command.CommandContext;
import com.nick22985.lib.command.CommandException;
import com.nick22985.lib.command.CommandNode;
import com.nick22985.lib.module.ModuleContext;
import com.nick22985.lib.text.ClickAction;
import com.nick22985.lib.text.ClickEvent;
import com.nick22985.lib.text.Formatting;
import com.nick22985.lib.text.HoverEvent;
import com.nick22985.lib.text.Style;
import com.nick22985.lib.text.Text;
import com.nick22985.lib.util.CommandUtil;
import java.math.BigDecimal;
import java.util.List;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class CalcCommands {
	private final ModuleContext ctx;

	public CalcCommands(ModuleContext ctx) {
		this.ctx = ctx;
	}

	public void register() {
		CommandUtil.contribute(this.ctx, Forensics.GROUP, CommandNode.literal("calc")
			.then(CommandNode.argument("expression", ArgSpec.greedy()).executes(this::calc)));
	}

	private void calc(CommandContext context) throws CommandException {
		String expression = context.string("expression");
		double value;
		try {
			value = new Calculator(expression).evaluate();
		} catch (CalcException e) {
			throw new CommandException(ForensicsCommandUtil.error("calc", e.getMessage(), e.position() + 1));
		}
		String result = Double.isFinite(value) ? BigDecimal.valueOf(value).stripTrailingZeros().toPlainString() : String.valueOf(value);
		Style style = Style.EMPTY.withColor(Formatting.GREEN)
			.withClickEvent(new ClickEvent(ClickAction.COPY_TO_CLIPBOARD, result))
			.withHoverEvent(HoverEvent.showText(this.ctx.tr("calc.copy")));
		context.feedback(Text.join(List.of(Text.literal(expression + " = ", Style.EMPTY.withColor(Formatting.GRAY)), Text.literal(result, style))));
	}
}
