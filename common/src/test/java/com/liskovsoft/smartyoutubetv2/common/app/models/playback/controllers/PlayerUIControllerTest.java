package com.liskovsoft.smartyoutubetv2.common.app.models.playback.controllers;

import android.content.Context;
import android.view.KeyEvent;

import com.liskovsoft.smartyoutubetv2.common.app.models.playback.listener.PlayerEventListener;
import com.liskovsoft.smartyoutubetv2.common.app.views.PlaybackView;
import com.liskovsoft.smartyoutubetv2.common.prefs.PlayerData;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.lang.reflect.Proxy;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28)
public class PlayerUIControllerTest {
    @Test
    public void testThatSpokenSubtitlesAreNotTranslations() {
        assertTrue(PlayerUIController.isSpoken("English (auto-generated)"));
        // From YouTube, for an English video and every language of the app
        for (String title : new String[] {
                "الإنجليزية (تم إنشاؤها تلقائيًا)", "ingilis (avtomatik yaradılmış)", "англійская (аўтаматычна згенерыравана)",
                "английски (автоматично генерирано)", "anglès (generat automàticament)", "Angličtina (vytvořeno automaticky)",
                "Engelsk (autogenereret)", "Englisch (automatisch erzeugt)", "Αγγλικά (δημιουργήθηκε αυτόματα)",
                "Inglés (generados automáticamente)", "inglise (automaatselt koostatud)", "انگلیسی (ایجادشده به\u200cصورت خودکار)",
                "Englanti (automaattisesti luotu)", "Anglais (générés automatiquement)", "inglés (xerados automaticamente)",
                "אנגלית (נוצר באופן אוטומטי)", "अंग्रेज़ी (अपने-आप जनरेट हुआ)", "Engleski (automatski generirano)",
                "angol (automatikusan létrehozott)", "անգլերեն (ավտոմատ ստեղծված)", "Inggris (dibuat otomatis)",
                "Inglese (generati automaticamente)", "英語 (自動生成)", "ინგლისური (ავტოგენერირებული)", "영어 (자동 생성됨)",
                "anglų (automatiškai sukurta)", "angļu (automātiski izveidots)", "engelsk (generert automatisk)",
                "Engels (automatisch gegenereerd)", "angielski (wygenerowane automatycznie)", "Inglês (gerada automaticamente)",
                "engleză (generată automat)", "Английский (создано автоматически)", "Angličtina (automaticky generované)",
                "angleščina (samodejno ustvarjeno)", "anglisht (Gjeneruar automatikisht)", "енглески (аутоматски генерисано)",
                "Engelska (autogenererad)", "ఇంగ్లీష్ (ఆటోమేటిక్\u200cగా రూపొందించబడింది)", "อังกฤษ (สร้างอัตโนมัติ)",
                "İngilizce (otomatik olarak oluşturuldu)", "Англійська (створено автоматично)", "Tiếng Anh (được tạo tự động)",
                "英语 (自动生成)", "英文 (自動產生)"}) {
            assertTrue(title, PlayerUIController.isSpoken(title));
        }
        assertFalse(PlayerUIController.isSpoken("English"));
        assertFalse(PlayerUIController.isSpoken("Chinese (Simplified)"));
        assertFalse(PlayerUIController.isSpoken("китайский (упрощенная)"));
        assertFalse(PlayerUIController.isSpoken("中文（简体）"));
    }

    @Test
    public void numberKeySeekConsumesEvent() {
        Context context = RuntimeEnvironment.getApplication();
        PlayerData playerData = PlayerData.instance(context);
        boolean wasNumberKeySeekEnabled = playerData.isNumberKeySeekEnabled();
        playerData.setNumberKeySeekEnabled(true);

        long[] seekPosition = {-1};
        PlaybackView player = (PlaybackView) Proxy.newProxyInstance(
                PlaybackView.class.getClassLoader(),
                new Class<?>[]{PlaybackView.class},
                (proxy, method, args) -> {
                    if (method.getName().equals("getDurationMs")) {
                        return 100_000L;
                    }
                    if (method.getName().equals("setPositionMs")) {
                        seekPosition[0] = (long) args[0];
                    }
                    if (method.getReturnType() == boolean.class) {
                        return false;
                    }
                    return null;
                });

        try {
            TestController controller = new TestController(context, playerData, player);

            assertTrue(controller.onKeyDown(KeyEvent.KEYCODE_3));
            assertEquals(30_000L, seekPosition[0]);
        } finally {
            playerData.setNumberKeySeekEnabled(wasNumberKeySeekEnabled);
        }
    }

    @Test
    public void languageNamesStartWithACapital() {
        assertEquals("Spanish (Latin America)", PlayerUIController.capitalize("spanish (latin america)"));
        assertEquals("", PlayerUIController.capitalize(""));
    }

    private static class TestController extends PlayerUIController {
        private final Context mContext;
        private final PlayerData mPlayerData;
        private final PlaybackView mPlayer;

        private TestController(Context context, PlayerData playerData, PlaybackView player) {
            mContext = context;
            mPlayerData = playerData;
            mPlayer = player;
        }

        @Override
        public Context getContext() {
            return mContext;
        }

        @Override
        public PlaybackView getPlayer() {
            return mPlayer;
        }

        @Override
        protected PlayerData getPlayerData() {
            return mPlayerData;
        }

        @Override
        protected <T extends PlayerEventListener> T getController(Class<T> clazz) {
            return clazz.cast(new VideoStateController() {
                @Override
                public void onSeekPositionChanged(long positionMs) {
                }
            });
        }
    }
}
