package net.pixeldreamstudios.difficultyplus.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.pixeldreamstudios.difficultyplus.internal.TaskScope;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(targets = "net.minecraft.server.level.ServerChunkCache$MainThreadExecutor")
public abstract class ChunkTaskMixin {

    @WrapMethod(method = "doRunTask")
    private void difficultyplus$markChunkTask(Runnable task, Operation<Void> original) {
        TaskScope.CHUNK_TASK.push();
        try {
            original.call(task);
        } finally {
            TaskScope.CHUNK_TASK.pop();
        }
    }
}
