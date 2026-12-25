package com.thao.pocowidget;

import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.os.Bundle;
import android.widget.RemoteViews;
import android.widget.RemoteViewsService;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Scrollable installed-games list for the widget's right section.
 * Slide up/down = native ListView scrolling (no arrows). Each row:
 * 3D glossy bubble (icon fitted whole, never stretched) + game name
 * centered under it + small plain FPS text under the name.
 * Tap a row to launch (fill-in intent into WidgetProvider's template).
 */
public class GameListService extends RemoteViewsService {

    @Override
    public RemoteViewsFactory onGetViewFactory(Intent intent) {
        return new GameFactory(getApplicationContext());
    }

    private static final class GameFactory implements RemoteViewsFactory {
        private final Context ctx;
        private List<GameCatalog.Game> games;
        private int theme = Themes.DEFAULT;
        private final Map<String, Bitmap> bubbleCache = new HashMap<>();

        GameFactory(Context ctx) {
            this.ctx = ctx;
        }

        @Override
        public void onCreate() {
            reload();
        }

        @Override
        public void onDataSetChanged() {
            // Called only when WidgetProvider explicitly notifies (theme
            // change or installed-games set changed) — never on the 1s
            // stats tick, so scroll position is preserved.
            reload();
        }

        private void reload() {
            games = GameCatalog.installedGames(ctx);
            int t = Themes.current(ctx);
            if (t != theme) {
                theme = t;
                bubbleCache.clear();
            }
        }

        @Override
        public void onDestroy() {
            bubbleCache.clear();
        }

        @Override
        public int getCount() {
            // One placeholder row when no catalog games are installed.
            return (games == null || games.isEmpty()) ? 1 : games.size();
        }

        @Override
        public RemoteViews getViewAt(int position) {
            RemoteViews row = new RemoteViews(ctx.getPackageName(),
                    R.layout.game_row);
            boolean hasGames = games != null && !games.isEmpty()
                    && position >= 0 && position < games.size();
            GameCatalog.Game game = hasGames ? games.get(position) : null;

            String key = game != null ? game.pkg : "__none__";
            Bitmap bubble = bubbleCache.get(key);
            if (bubble == null) {
                Bitmap icon = game != null
                        ? GameCatalog.iconBitmap(ctx, game, 256) : null;
                bubble = ThemeRenderer.renderBubble(theme, icon);
                bubbleCache.put(key, bubble);
            }
            row.setImageViewBitmap(R.id.row_bubble, bubble);
            row.setTextViewText(R.id.row_name,
                    game != null ? game.name : "No games found");
            row.setTextColor(R.id.row_name, Color.WHITE);
            row.setTextViewText(R.id.row_fps,
                    game != null ? (game.fps + " FPS") : "-- FPS");
            row.setTextColor(R.id.row_fps, ThemeRenderer.fpsTextColor(theme));

            Intent fillIn = new Intent();
            Bundle extras = new Bundle();
            extras.putString(WidgetProvider.EXTRA_PKG,
                    game != null ? game.pkg : "");
            fillIn.putExtras(extras);
            row.setOnClickFillInIntent(R.id.row_root, fillIn);
            return row;
        }

        @Override
        public RemoteViews getLoadingView() {
            return null; // default loading view
        }

        @Override
        public int getViewTypeCount() {
            return 1;
        }

        @Override
        public long getItemId(int position) {
            if (games != null && position >= 0 && position < games.size()) {
                return games.get(position).pkg.hashCode();
            }
            return 0L;
        }

        @Override
        public boolean hasStableIds() {
            return true;
        }
    }
}
