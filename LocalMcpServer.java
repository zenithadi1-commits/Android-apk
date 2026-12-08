package com.example.geminiagent;

import fi.iki.elonen.NanoHTTPD;
import org.json.JSONObject;
import org.json.JSONArray;
import java.util.Map;

public class LocalMcpServer extends NanoHTTPD {
    public LocalMcpServer() throws java.io.IOException { super("127.0.0.1", 8765); start(SOCKET_READ_TIMEOUT, false); }
    @Override public Response serve(IHTTPSession session) {
        try {
            if (!Method.POST.equals(session.getMethod())) return newFixedLengthResponse(Response.Status.METHOD_NOT_ALLOWED,"application/json","{}");
            Map<String,String> files=new java.util.HashMap<>(); session.parseBody(files);
            JSONObject req=new JSONObject(files.get("postData"));
            String method=req.optString("method","");
            JSONObject result=new JSONObject();
            if("initialize".equals(method)) {
                result.put("protocolVersion","2024-11-05");
                result.put("capabilities",new JSONObject().put("tools",new JSONObject()));
                result.put("serverInfo",new JSONObject().put("name","android-accessibility-mcp").put("version","1.0"));
            } else if("tools/list".equals(method)) {
                JSONArray tools=new JSONArray();
                tools.put(tool("get_screen","Read visible Android UI",new JSONObject()));
                tools.put(tool("tap_text","Tap a visible element by exact text",schema("text")));
                tools.put(tool("input_text","Enter text into the focused editable field",schema("text")));
                tools.put(tool("tap","Tap screen coordinates",new JSONObject().put("type","object").put("properties",new JSONObject().put("x",prop("number")).put("y",prop("number"))).put("required",new JSONArray().put("x").put("y"))));
                tools.put(tool("swipe","Swipe between screen coordinates",new JSONObject().put("type","object").put("properties",new JSONObject().put("x1",prop("number")).put("y1",prop("number")).put("x2",prop("number")).put("y2",prop("number")))));
                tools.put(tool("back","Press Android Back",new JSONObject()));
                tools.put(tool("launch_app","Launch an installed app by package name",schema("package")));
                result.put("tools",tools);
            } else if("tools/call".equals(method)) {
                JSONObject params=req.optJSONObject("params"); String name=params==null?"":params.optString("name","");
                JSONObject args=params==null?new JSONObject():params.optJSONObject("arguments");
                AgentAccessibilityService svc=AgentAccessibilityService.instance;
                JSONObject data=svc==null?new JSONObject().put("success",false).put("error","Enable the Gemini Agent Accessibility Service first"):svc.call(name,args==null?new JSONObject():args);
                result.put("content",new JSONArray().put(new JSONObject().put("type","text").put("text",data.toString())));
                result.put("isError",!data.optBoolean("success",true));
            } else { result.put("message","Method not implemented"); }
            JSONObject response=new JSONObject().put("jsonrpc","2.0").put("id",req.opt("id")).put("result",result);
            return newFixedLengthResponse(Response.Status.OK,"application/json",response.toString());
        } catch(Exception e) {
            try { return newFixedLengthResponse(Response.Status.INTERNAL_ERROR,"application/json",new JSONObject().put("error",e.toString()).toString()); }
            catch(Exception ignored){ return newFixedLengthResponse("{}"); }
        }
    }
    private JSONObject prop(String type)throws Exception{return new JSONObject().put("type",type);}
    private JSONObject schema(String key)throws Exception{return new JSONObject().put("type","object").put("properties",new JSONObject().put(key,prop("string"))).put("required",new JSONArray().put(key));}
    private JSONObject tool(String name,String description,JSONObject input)throws Exception{return new JSONObject().put("name",name).put("description",description).put("inputSchema",input);}
}
