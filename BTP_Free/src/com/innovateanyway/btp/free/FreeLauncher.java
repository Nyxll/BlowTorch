package com.innovateanyway.btp.free;

import com.innovateanyway.btp.R;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;

public class FreeLauncher extends Activity {
    /** Called when the activity is first created. */
    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.new_launcher_layout);
        com.innovateanyway.btp.util.EdgeInsets.pad(findViewById(android.R.id.content));

        Intent launch = new Intent(this,com.innovateanyway.btp.launcher.Launcher.class);
        launch.putExtra("LAUNCH_MODE","com.innovateanyway.btp.free");
        this.startActivity(launch);
        
        this.finish();
    }
}