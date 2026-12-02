package com.nick22985.nbteditor.tabs.sign;

import com.nick22985.nbteditor.api.editor.EditorPane;
import com.nick22985.nbteditor.api.editor.EditorSession;
import com.nick22985.nbteditor.api.editor.EditorTab;
import com.nick22985.lib.module.ModuleContext;
import com.nick22985.nbteditor.api.target.SubjectKind;
import com.nick22985.lib.text.Text;
import com.nick22985.lib.util.BlockEntityUtil;
import com.nick22985.lib.util.SignUtil;

/**
 * @author nick22985 Created on 11/20/26 for NBT-Editor
 */
public final class SignTab implements EditorTab {
	public static final String ID = "sign";

	private final ModuleContext ctx;

	public SignTab(ModuleContext ctx) {
		this.ctx = ctx;
	}

	@Override
	public String id() {
		return ID;
	}

	@Override
	public Text label() {
		return this.ctx.tr("tab");
	}

	@Override
	public boolean applies(EditorSession session) {
		SubjectKind kind = session.kind();
		return (kind == SubjectKind.ITEM || kind == SubjectKind.BLOCK) && SignUtil.isSign(BlockEntityUtil.blockId(session.root(), session.isItem()));
	}

	@Override
	public EditorPane create(EditorSession session) {
		return new SignPane(session, this.ctx);
	}
}
