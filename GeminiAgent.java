package com.example.geminiagent;

import okhttp3.*;
import org.json.*;
import java.io.IOException;

public class GeminiAgent {
    public interface Listener { void log(String s); void done(String s); }
    private final OkHttpClient http=new OkHttpClient();
    private final String apiKey;
    private final Listener listener;
    private LocalMcpServer mcp;
    public GeminiAgent(String key,Listener l){apiKey=key;listener=l;}
    public void run(String prompt) {
        new Thread(() -> {
            try {
                if(AgentAccessibilityService.instance==null) throw new Exception("Enable Accessibility Service in Android Settings, then return to the app.");
                mcp=new LocalMcpServer();
                listener.log("Local Android MCP endpoint started on 127.0.0.1:8765");
                JSONArray contents=new JSONArray();
                contents.put(new JSONObject().put("role","user").put("parts",new JSONArray().put(new JSONObject().put("text",
                    "You are an Android automation agent. Use only the declared tools. First inspect the screen. Make a short plan, execute one action at a time, inspect again after actions, and verify completion. Never perform payments, purchases, send messages, delete data, or submit applications without asking the user for explicit approval. If approval is needed, stop and explain. User task: "+prompt))));
                JSONArray declarations=toolDeclarations();
                for(int step=0;step<20;step++) {
                    listener.log("Gemini planning / execution step "+(step+1));
                    JSONObject body=new JSONObject().put("contents",contents)
                        .put("tools",new JSONArray().put(new JSONObject().put("functionDeclarations",declarations)))
                        .put("generationConfig",new JSONObject().put("temperature",0.2));
                    Request req=new Request.Builder().url("https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key="+apiKey)
                        .post(RequestBody.create(body.toString(),MediaType.parse("application/json"))).build();
                    Response resp=http.newCall(req).execute();
                    String raw=resp.body().string();
                    if(!resp.isSuccessful()) throw new Exception("Gemini API error "+resp.code()+": "+raw);
                    JSONObject data=new JSONObject(raw);
                    JSONObject content=data.getJSONArray("candidates").getJSONObject(0).getJSONObject("content");
                    contents.put(content);
                    JSONArray parts=content.getJSONArray("parts");
                    boolean called=false;
                    JSONArray functionResponses=new JSONArray();
                    for(int i=0;i<parts.length();i++){
                        JSONObject part=parts.getJSONObject(i);
                        if(part.has("text")) listener.log(part.getString("text"));
                        if(part.has("functionCall")){
                            called=true; JSONObject fc=part.getJSONObject("functionCall");
                            String name=fc.getString("name"); JSONObject args=fc.optJSONObject("args"); if(args==null)args=new JSONObject();
                            listener.log("MCP tool: "+name+" "+args);
                            JSONObject toolResult=callMcp(name,args);
                            functionResponses.put(new JSONObject().put("functionResponse",new JSONObject().put("name",name).put("response",toolResult)));
                        }
                    }
                    if(!called){ listener.done("Task finished. Review the execution log and verify the result on your phone."); return; }
                    contents.put(new JSONObject().put("role","user").put("parts",functionResponses));
                }
                listener.done("Stopped after 20 steps to prevent runaway automation.");
            } catch(Exception e){listener.done("Error: "+e.getMessage());}
            finally { if(mcp!=null)mcp.stop(); }
        }).start();
    }
    private JSONObject callMcp(String name,JSONObject args)throws Exception {
        JSONObject rpc=new JSONObject().put("jsonrpc","2.0").put("id",1).put("method","tools/call")
            .put("params",new JSONObject().put("name",name).put("arguments",args));
        Request req=new Request.Builder().url("http://127.0.0.1:8765/mcp").post(RequestBody.create(rpc.toString(),MediaType.parse("application/json"))).build();
        try(Response r=http.newCall(req).execute()){return new JSONObject(r.body().string()).optJSONObject("result");}
    }
    private JSONArray toolDeclarations()throws Exception {
        JSONArray a=new JSONArray();
        a.put(fn("get_screen","Inspect visible screen; call after every important action",new JSONObject()));
        a.put(fn("tap_text","Tap an element by exact visible text",strSchema("text")));
        a.put(fn("input_text","Type into the currently focused field",strSchema("text")));
        a.put(fn("tap","Tap coordinates in screen pixels",new JSONObject().put("type","object").put("properties",new JSONObject().put("x",num()).put("y",num())).put("required",new JSONArray().put("x").put("y"))));
        a.put(fn("swipe","Swipe screen coordinates",new JSONObject().put("type","object").put("properties",new JSONObject().put("x1",num()).put("y1",num()).put("x2",num()).put("y2",num()))));
        a.put(fn("back","Press Android Back",new JSONObject()));
        a.put(fn("launch_app","Launch an installed Android app using its package name",strSchema("package")));
        return a;
    }
    private JSONObject num()throws Exception{return new JSONObject().put("type","number");}
    private JSONObject strSchema(String k)throws Exception{return new JSONObject().put("type","object").put("properties",new JSONObject().put(k,new JSONObject().put("type","string"))).put("required",new JSONArray().put(k));}
    private JSONObject fn(String n,String d,JSONObject s)throws Exception{return new JSONObject().put("name",n).put("description",d).put("parameters",s);}
}
