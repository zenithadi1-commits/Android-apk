package com.example.geminiagent;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.graphics.Path;
import android.os.Bundle;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.content.Intent;
import android.content.pm.PackageManager;
import org.json.JSONObject;
import org.json.JSONArray;

public class AgentAccessibilityService extends AccessibilityService {
    public static volatile AgentAccessibilityService instance;
    @Override public void onServiceConnected() { super.onServiceConnected(); instance = this; }
    @Override public void onAccessibilityEvent(AccessibilityEvent event) {}
    @Override public void onInterrupt() {}
    @Override public void onDestroy() { instance = null; super.onDestroy(); }

    public synchronized JSONObject screen() {
        JSONObject out = new JSONObject();
        JSONArray nodes = new JSONArray();
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root != null) collect(root, nodes, 0);
        try { out.put("visible_elements", nodes); out.put("count", nodes.length()); } catch(Exception ignored) {}
        return out;
    }
    private void collect(AccessibilityNodeInfo n, JSONArray arr, int depth) {
        if (n == null || depth > 18 || arr.length() > 250) return;
        CharSequence t=n.getText(), d=n.getContentDescription();
        if ((t != null && t.length()>0) || (d != null && d.length()>0)) {
            JSONObject o=new JSONObject();
            try {
                o.put("text", t == null ? "" : t.toString());
                o.put("description", d == null ? "" : d.toString());
                o.put("clickable", n.isClickable());
                o.put("class", String.valueOf(n.getClassName()));
                arr.put(o);
            } catch(Exception ignored) {}
        }
        for(int i=0;i<n.getChildCount();i++) collect(n.getChild(i),arr,depth+1);
    }
    public JSONObject call(String name, JSONObject args) {
        JSONObject result = new JSONObject();
        try {
            switch(name) {
                case "get_screen": return screen();
                case "tap_text": {
                    String target=args.optString("text","");
                    boolean ok=clickText(getRootInActiveWindow(),target);
                    result.put("success",ok); result.put("message",ok?"Tapped matching element":"No matching clickable element found"); break;
                }
                case "input_text": {
                    String value=args.optString("text","");
                    AccessibilityNodeInfo root=getRootInActiveWindow();
                    AccessibilityNodeInfo node=findFocused(root);
                    boolean ok=false;
                    if(node!=null) { Bundle b=new Bundle(); b.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE,value); ok=node.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT,b); }
                    result.put("success",ok); result.put("message",ok?"Text entered":"No focused editable field"); break;
                }
                case "tap": {
                    float x=(float)args.optDouble("x",0), y=(float)args.optDouble("y",0);
                    Path p=new Path(); p.moveTo(x,y);
                    GestureDescription g=new GestureDescription.Builder().addStroke(new GestureDescription.StrokeDescription(p,0,100)).build();
                    boolean ok=dispatchGesture(g,null,null); result.put("success",ok); break;
                }
                case "swipe": {
                    float x1=(float)args.optDouble("x1",500), y1=(float)args.optDouble("y1",1400);
                    float x2=(float)args.optDouble("x2",500), y2=(float)args.optDouble("y2",500);
                    Path p=new Path(); p.moveTo(x1,y1); p.lineTo(x2,y2);
                    GestureDescription g=new GestureDescription.Builder().addStroke(new GestureDescription.StrokeDescription(p,0,450)).build();
                    result.put("success",dispatchGesture(g,null,null)); break;
                }
                case "back": result.put("success",performGlobalAction(GLOBAL_ACTION_BACK)); break;
                case "launch_app": {
                    String pkg=args.optString("package","");
                    Intent i=getPackageManager().getLaunchIntentForPackage(pkg);
                    if(i!=null){ i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK); startActivity(i); result.put("success",true); }
                    else { result.put("success",false); result.put("message","Package not found or not launchable"); }
                    break;
                }
                default: result.put("success",false); result.put("error","Unknown tool");
            }
        } catch(Exception e) { try { result.put("success",false); result.put("error",e.toString()); } catch(Exception ignored) {} }
        return result;
    }
    private boolean clickText(AccessibilityNodeInfo n,String target) {
        if(n==null) return false;
        CharSequence t=n.getText(), d=n.getContentDescription();
        if((t!=null && t.toString().equalsIgnoreCase(target)) || (d!=null && d.toString().equalsIgnoreCase(target))) {
            if(n.isClickable()) return n.performAction(AccessibilityNodeInfo.ACTION_CLICK);
            AccessibilityNodeInfo p=n.getParent(); if(p!=null && p.isClickable()) return p.performAction(AccessibilityNodeInfo.ACTION_CLICK);
        }
        for(int i=0;i<n.getChildCount();i++) if(clickText(n.getChild(i),target)) return true;
        return false;
    }
    private AccessibilityNodeInfo findFocused(AccessibilityNodeInfo n) {
        if(n==null) return null;
        if(n.isFocused() && n.isEditable()) return n;
        for(int i=0;i<n.getChildCount();i++){ AccessibilityNodeInfo r=findFocused(n.getChild(i)); if(r!=null)return r; }
        return null;
    }
}
