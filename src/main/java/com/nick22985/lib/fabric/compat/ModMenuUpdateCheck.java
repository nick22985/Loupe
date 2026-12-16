package com.nick22985.lib.fabric.compat;

//? if >=1.20.4 {
import com.nick22985.lib.fabric.LibRuntime;
import com.nick22985.lib.module.Kernel;
import com.nick22985.lib.update.UpdateChecker;
import com.nick22985.lib.update.UpdatePlan;
import com.terraformersmc.modmenu.api.UpdateInfo;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * @author nick22985 Created on 12/16/26 for NBT-Editor
 */
public final class ModMenuUpdateCheck implements com.terraformersmc.modmenu.api.UpdateChecker {
	private static final long START_WAIT_S = 60;

	private final boolean report;

	public ModMenuUpdateCheck(boolean report) {
		this.report = report;
	}

	@Override
	public UpdateInfo checkForUpdates() {
		if (!this.report) {
			return null;
		}
		Kernel kernel;
		try {
			kernel = LibRuntime.INSTANCE.started().get(START_WAIT_S, TimeUnit.SECONDS);
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			return null;
		} catch (ExecutionException | TimeoutException e) {
			return null;
		}
		UpdateChecker checker = kernel.services().find(UpdateChecker.class).orElse(null);
		UpdatePlan plan = checker == null ? null : checker.await();
		if (plan == null || checker.skipped(plan)) {
			return null;
		}
		return new ModMenuUpdate(plan.release().page());
	}
}
//?}
