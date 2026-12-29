package io.github.davidjackson.eclipsewallpaper;

import android.app.Activity;
import android.app.WallpaperManager;
import android.content.ActivityNotFoundException;
import android.content.ComponentName;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

/** Choose one of the wallpapers, then see the system's preview of it with its "Set wallpaper" button. */
public class MainActivity extends Activity {
    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.main);
        findViewById(R.id.centred).setOnClickListener(v -> preview(CentredWallpaper.class));
        findViewById(R.id.landscape).setOnClickListener(v -> preview(EclipseWallpaper.class));
    }

    private void preview(Class<?> wallpaper) {
        EclipseWallpaper.views(this).edit().remove(wallpaper.getName()).apply();       // start with the view chosen here
        try {
            startActivity(new Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER).putExtra(
                    WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT, new ComponentName(this, wallpaper)));
        } catch (ActivityNotFoundException e) {
            try {
                startActivity(new Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER));
            } catch (ActivityNotFoundException e2) {
                Toast.makeText(this, R.string.no_picker, Toast.LENGTH_LONG).show();
            }
        }
    }
}
