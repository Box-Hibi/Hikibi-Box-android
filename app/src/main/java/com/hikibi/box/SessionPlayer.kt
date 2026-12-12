package com.hikibi.box

import android.os.Looper
import androidx.media3.common.*
import com.google.common.util.concurrent.Futures

object NativeQueue {
    @JvmStatic fun target(index:Int, size:Int, direction:Int, repeat:Int, planned:Int):Int {
        if(index !in 0 until size) return -1
        if(direction>0 && repeat==2) return index
        if(direction>0 && planned in 0 until size) return planned
        val n=index+direction
        return when {
            n in 0 until size -> n
            repeat==1 -> Math.floorMod(n,size)
            else -> -1
        }
    }
}

@androidx.media3.common.util.UnstableApi
internal class SessionPlayer(private val service:PlaybackService):SimpleBasePlayer(Looper.getMainLooper()) {
    private val commands=Player.Commands.Builder().addAll(
        Player.COMMAND_PLAY_PAUSE, Player.COMMAND_GET_CURRENT_MEDIA_ITEM,
        Player.COMMAND_GET_TIMELINE, Player.COMMAND_GET_METADATA, Player.COMMAND_SEEK_IN_CURRENT_MEDIA_ITEM,
        Player.COMMAND_SEEK_TO_NEXT, Player.COMMAND_SEEK_TO_PREVIOUS, Player.COMMAND_STOP
    ).build()

    fun refresh() = invalidateState()

    override fun getState():State = with(service) {
        val builder=State.Builder().setAvailableCommands(commands)
        val source=activeTrack ?: return builder.build()
        val info=item()
        val meta=MediaMetadata.Builder().setTitle(info.optString("title","HiKibi Box"))
            .setArtist(info.optString("artist"))
        info.optString("image").takeIf{it.startsWith("https://")}?.let{meta.setArtworkUri(android.net.Uri.parse(it))}
        val track=MediaItem.Builder().setMediaId(source).setMediaMetadata(meta.build()).build()
        val entry=MediaItemData.Builder(source).setMediaItem(track).setIsSeekable(true)
        if(ready) player.duration.takeIf{it>0}?.let{entry.setDurationUs(it*1000L)}
        builder.setPlaylist(listOf(entry.build()))
            .setPlayWhenReady(wantsPlay,Player.PLAY_WHEN_READY_CHANGE_REASON_USER_REQUEST)
            .setPlaybackState(when {
                ready -> Player.STATE_READY
                wantsPlay -> Player.STATE_BUFFERING
                else -> Player.STATE_IDLE
            }).setContentPositionMs(position().toLong()).build()
    }

    override fun handleSetPlayWhenReady(value:Boolean) = Futures.immediateVoidFuture().also {
        if(value!=service.wantsPlay) { if(value)service.toggle() else service.pause() }
    }
    override fun handleStop() = Futures.immediateVoidFuture().also {service.pause()}
    override fun handleSeek(mediaItemIndex:Int,positionMs:Long,seekCommand:Int) = Futures.immediateVoidFuture().also {
        when(seekCommand){
            Player.COMMAND_SEEK_TO_NEXT -> service.command("next")
            Player.COMMAND_SEEK_TO_PREVIOUS -> service.command("previous")
            else -> service.seek(positionMs.coerceAtLeast(0).toInt())
        }
    }
}
