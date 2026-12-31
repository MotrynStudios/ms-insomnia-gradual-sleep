package msze.sleep;

import com.illusivesoulworks.comforts.ComfortsNeoForgeMod;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.attachment.IAttachmentHolder;

final class ComfortsIntegration {
    private ComfortsIntegration() {}

    static void preserveTimers(ServerPlayer source, ServerPlayer player) {
        var sleepType = ComfortsNeoForgeMod.SLEEP_DATA.get();
        var oldSleep = ((IAttachmentHolder) source).getData(sleepType);
        var newSleep = ((IAttachmentHolder) player).getData(sleepType);
        newSleep.setWakeTime(oldSleep.getWakeTime());
        newSleep.setTiredTime(oldSleep.getTiredTime());
    }
}
