package com.dream.dreamsafemode;

import android.app.Activity;
import android.os.Bundle;
import android.os.Handler;
import android.widget.TextView;
import android.view.Window;
import android.view.WindowManager;
import android.app.Dialog;
import com.dream.dreamsafemode.view.CustomDialog;
public class DialogActivity extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        showDialog();
    }

    private void showDialog() {
        final Dialog dialog = new Dialog(this, android.R.style.Theme_Translucent_NoTitleBar);
        dialog.setContentView(R.layout.dialog); // 自定义布局
        dialog.setCancelable(false);

        // 核心：强制使用 overlay 类型，确保输入一次就响应
        Window window = dialog.getWindow();
        if (window != null) {
            window.setType(WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY);
            window.addFlags(WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
                    | WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH);
        }
        WindowManager.LayoutParams params = window.getAttributes();
        params.gravity = android.view.Gravity.CENTER_HORIZONTAL | android.view.Gravity.BOTTOM;
        params.y = 50; // y 向上偏移多少像素，可以调节
        window.setAttributes(params);

        // 可选：固定宽高
        window.setLayout(WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT);
        dialog.show();

        TextView tvOk = dialog.findViewById(R.id.ok);
        // 核心：按钮直接获取焦点
        tvOk.setFocusableInTouchMode(true);
        tvOk.requestFocus();
        tvOk.post(() -> tvOk.requestFocus());

        tvOk.setOnClickListener(v -> {
            dialog.dismiss();
            finish(); // 关闭 Activity
        });

        // 自动关闭
        new Handler().postDelayed(() -> {
            if (dialog.isShowing()) {
                dialog.dismiss();
                finish();
            }
        }, 10000);
    }

    @Override
    public void onBackPressed() {
        // 禁止返回
    }
}