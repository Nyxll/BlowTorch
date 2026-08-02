package com.innovateanyway.btp.util;

import android.view.View;
import androidx.core.graphics.Insets;
import androidx.core.view.OnApplyWindowInsetsListener;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public class EdgeInsets {
	public static void pad(View content) {
		ViewCompat.setOnApplyWindowInsetsListener(content, new OnApplyWindowInsetsListener() {
			public WindowInsetsCompat onApplyWindowInsets(View v, WindowInsetsCompat insets) {
				Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
				v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
				return insets;
			}
		});
	}
}
