package io.trtc.liveexample.App.ExampleList

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import io.trtc.liveexample.R
import io.trtc.liveexample.Common.ExampleActivity
import io.trtc.liveexample.Basic.StartLive.StartLiveActivity
import io.trtc.liveexample.Basic.LiveList.LiveListActivity
import io.trtc.liveexample.Basic.WatchLive.WatchLiveActivity
import io.trtc.liveexample.Basic.CoGuestAudience.AudienceCoGuestActivity
import io.trtc.liveexample.Basic.CoGuestHost.HostCoGuestManagementActivity
import io.trtc.liveexample.Advanced.CoHost.CoHostActivity
import io.trtc.liveexample.Advanced.PK.BattleActivity
import io.trtc.liveexample.Advanced.DeviceControl.DeviceControlActivity
import io.trtc.liveexample.Advanced.BasicBeauty.BasicBeautyActivity
import io.trtc.liveexample.Advanced.AudioEffect.AudioEffectActivity
import io.trtc.liveexample.Advanced.BackgroundMusic.BackgroundMusicActivity
import io.trtc.liveexample.Advanced.Barrage.BarrageActivity
import io.trtc.liveexample.Advanced.Like.LikeActivity
import io.trtc.liveexample.Advanced.Gift.GiftActivity
import io.trtc.liveexample.Advanced.AudienceManagement.AudienceManagementActivity
import io.trtc.liveexample.Advanced.LiveStatistics.LiveStatisticsActivity

internal enum class ExampleCatalog(
    val id: String,
    @param:StringRes val title: Int,
    @param:StringRes val description: Int,
    @param:DrawableRes val icon: Int,
    val destination: Class<out ExampleActivity>,
) {
    START_LIVE(
        "pusher", R.string.home_start_live_title, R.string.home_start_live_description,
        R.drawable.example_broadcast, StartLiveActivity::class.java,
    ),
    LIVE_LIST(
        "list", R.string.home_live_list_title, R.string.home_live_list_description,
        R.drawable.example_list, LiveListActivity::class.java,
    ),
    WATCH_LIVE(
        "player", R.string.home_watch_live_title, R.string.home_watch_live_description,
        R.drawable.example_play, WatchLiveActivity::class.java,
    ),
    HOST_CO_GUEST_MANAGEMENT(
        "seats", R.string.home_host_co_guest_management_title, R.string.home_host_co_guest_management_description,
        R.drawable.example_grid, HostCoGuestManagementActivity::class.java,
    ),
    AUDIENCE_CO_GUEST(
        "apply", R.string.home_audience_co_guest_title, R.string.home_audience_co_guest_description,
        R.drawable.example_mic, AudienceCoGuestActivity::class.java,
    ),
    CO_HOST(
        "coHost", R.string.home_co_host_title, R.string.home_co_host_description,
        R.drawable.example_link, CoHostActivity::class.java,
    ),
    BATTLE(
        "battle", R.string.home_battle_title, R.string.home_battle_description,
        R.drawable.example_battle, BattleActivity::class.java,
    ),
    DEVICE_CONTROL(
        "devices", R.string.home_device_control_title, R.string.home_device_control_description,
        R.drawable.example_devices, DeviceControlActivity::class.java,
    ),
    BASIC_BEAUTY(
        "beauty", R.string.home_basic_beauty_title, R.string.home_basic_beauty_description,
        R.drawable.example_sparkle, BasicBeautyActivity::class.java,
    ),
    AUDIO_EFFECT(
        "effects", R.string.home_audio_effect_title, R.string.home_audio_effect_description,
        R.drawable.example_audio, AudioEffectActivity::class.java,
    ),
    BACKGROUND_MUSIC(
        "music", R.string.home_background_music_title, R.string.home_background_music_description,
        R.drawable.example_music, BackgroundMusicActivity::class.java,
    ),
    BARRAGE(
        "comments", R.string.home_barrage_title, R.string.home_barrage_description,
        R.drawable.example_chat, BarrageActivity::class.java,
    ),
    LIKE(
        "likes", R.string.home_like_title, R.string.home_like_description,
        R.drawable.example_heart, LikeActivity::class.java,
    ),
    GIFT(
        "gifts", R.string.home_gift_title, R.string.home_gift_description,
        R.drawable.example_gift, GiftActivity::class.java,
    ),
    AUDIENCE_MANAGEMENT(
        "audience", R.string.home_audience_management_title, R.string.home_audience_management_description,
        R.drawable.example_users, AudienceManagementActivity::class.java,
    ),
    LIVE_STATISTICS(
        "statistics", R.string.home_live_statistics_title, R.string.home_live_statistics_description,
        R.drawable.example_chart, LiveStatisticsActivity::class.java,
    );

    companion object {
        val basic = listOf(START_LIVE, LIVE_LIST, WATCH_LIVE, HOST_CO_GUEST_MANAGEMENT, AUDIENCE_CO_GUEST)
        val advanced = entries.filterNot { it in basic }
    }
}
