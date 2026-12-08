package com.example.geminiagent;

import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.provider.Settings;
import android.view.View;
import android.widget.*;
import android.text.InputType;

public class MainActivity extends Activity {
    EditText key, task; TextView log; Button run;
    @Override public void onCreate(Bundle b){
        super.onCreate(b);
        LinearLayout root=new LinearLayout(this); root.setOrientation(1); root.setPadding(28,32,28,24);
        TextView title=new TextView(this); title.setText("Gemini Android Agent"); title.setTextSize(24); root.addView(title);
        TextView note=new TextView(this); note.setText("Independent on-device automation • Gemini 2.5 Flash"); root.addView(note);
        Button settings=new Button(this); settings.setText("Enable Android Accessibility"); settings.setOnClickListener(v->startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))); root.addView(settings);
        key=new EditText(this); key.setHint("Gemini API key (AI Studio)"); key.setSingleLine(true); key.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD); root.addView(key);
        task=new EditText(this); task.setHint("Describe the Android task you want to perform"); task.setMinLines(3); task.setGravity(48); root.addView(task);
        run=new Button(this); run.setText("Plan and execute"); root.addView(run);
        TextView label=new TextView(this); label.setText("Execution log"); root.addView(label);
        ScrollView scroll=new ScrollView(this); log=new TextView(this); log.setText("1. Enable Accessibility above.\n2. Add your Gemini API key.\n3. Enter a task."); scroll.addView(log); root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        setContentView(root);
        run.setOnClickListener(v->{
            String k=key.getText().toString().trim(), t=task.getText().toString().trim();
            if(k.isEmpty()||t.isEmpty()){Toast.makeText(this,"Enter API key and task",Toast.LENGTH_SHORT).show();return;}
            run.setEnabled(false); append("Starting agent...");
            new GeminiAgent(k,new GeminiAgent.Listener(){
                public void log(String s){runOnUiThread(()->append(s));}
                public void done(String s){runOnUiThread(()->{append(s);run.setEnabled(true);});}
            }).run(t);
        });
    }
    void append(String s){log.append("\n\n"+s);}
}
