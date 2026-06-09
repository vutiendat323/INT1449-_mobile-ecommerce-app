package com.example.app.Util;

import android.view.MotionEvent;
import android.view.View;

import androidx.viewpager2.widget.ViewPager2;

public class ViewPager2TouchHelper {

    public static void fixNestedScrolling(ViewPager2 viewPager) {
        View inner = viewPager.getChildAt(0);
        if (inner == null) return;
        inner.setOnTouchListener(new View.OnTouchListener() {
            private float startX;
            private float startY;

            @Override
            public boolean onTouch(View v, MotionEvent event) {
                switch (event.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        startX = event.getX();
                        startY = event.getY();
                        v.getParent().requestDisallowInterceptTouchEvent(true);
                        break;
                    case MotionEvent.ACTION_MOVE:
                        float dx = Math.abs(event.getX() - startX);
                        float dy = Math.abs(event.getY() - startY);
                        v.getParent().requestDisallowInterceptTouchEvent(dx > dy);
                        break;
                    case MotionEvent.ACTION_UP:
                    case MotionEvent.ACTION_CANCEL:
                        v.getParent().requestDisallowInterceptTouchEvent(false);
                        break;
                    default:
                        break;
                }
                return false;
            }
        });
    }
}
