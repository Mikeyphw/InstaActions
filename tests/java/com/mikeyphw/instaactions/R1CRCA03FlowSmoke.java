package com.mikeyphw.instaactions;

import java.io.File;
import java.lang.reflect.Field;
import static com.mikeyphw.instaactions.R1CRCA03Capture.Site;
import static com.mikeyphw.instaactions.R1CRCA03Runtime.Kind;

public final class R1CRCA03FlowSmoke {
    static int checks;
    static void check(boolean condition){checks++;if(!condition)throw new AssertionError("check "+checks);}
    static void set(String name,Object value)throws Exception{Field f=R1CRCA03Runtime.class.getDeclaredField(name);f.setAccessible(true);f.set(null,value);}
    public static class Selector {public int selector=1;public Object input=new Input();public Object state=new State();}
    public static class Input {public Object backing=new Object();}
    public static class State {public Object media=new Object();}
    static void sample(R1CRCA03Capture c, boolean result){R1CRCA03Capture.Ticket t=c.ticket();c.record(t,Site.REELS_UI,0);for(int i=0;i<3;i++)c.record(t,Site.REELS_DATA,result?0:1);}
    public static void main(String[] args)throws Exception{
        R1CRCA03Capture c=new R1CRCA03Capture();
        check(c.start(false).startsWith("Start refused"));check(c.ticket()==null);check(c.confirmSwitch().startsWith("Switch confirmation refused"));
        c.start(true);check(c.active()==0);R1CRCA03Capture.Ticket a1=c.ticket();check(c.start(true).startsWith("Start refused"));
        check(c.stop().startsWith("No completed"));check(c.active()==0);check(c.confirmSwitch().startsWith("Switch confirmation refused"));
        sample(c,false);for(int i=0;i<5000;i++)c.record(a1,Site.REELS_DATA,1);check(c.count(0,Site.REELS_DATA)==4096);
        c.stop();check(c.stage()==R1CRCA03Capture.Stage.B_SWITCH);check(c.start(true).startsWith("Start refused"));c.confirmSwitch();c.start(true);check(c.active()==1);
        c.record(a1,Site.REELS_UI,0);check(c.count(1,Site.REELS_UI)==0);sample(c,true);R1CRCA03Capture.Ticket b=c.ticket();c.discard();check(c.count(0,Site.REELS_DATA)==4096);check(c.count(1,Site.REELS_DATA)==0);
        c.start(true);c.record(b,Site.REELS_UI,0);check(c.count(1,Site.REELS_UI)==0);sample(c,true);c.stop();check(c.stage()==R1CRCA03Capture.Stage.A2_SWITCH);
        c.confirmSwitch();c.start(true);check(c.active()==2);sample(c,false);check(c.count(2,Site.REELS_DATA)==3);check(c.bucket(2,Site.REELS_DATA,1)==3);c.stop();
        check(c.stage()==R1CRCA03Capture.Stage.COMPLETE);check(c.report().contains("REPLICATED_MANUAL_ASSOCIATION"));check(c.report().contains("TIMELINE_LAST=112"));
        c.reset();check(c.count(0,Site.REELS_DATA)==0&&c.count(1,Site.REELS_DATA)==0&&c.count(2,Site.REELS_DATA)==0);check(c.report().contains("INSUFFICIENT_COMPLETED_SAMPLES"));c.start(true);
        Object m=new Object();c.model(c.ticket(),m,true,0);c.model(c.ticket(),new Object(),false,0);c.model(c.ticket(),m,false,1);check(c.report().contains("SAME_WEAK_MODEL_POST_REFRESH_READS=1 mismatched=1"));
        for(int i=0;i<257;i++)c.model(c.ticket(),new Object(),true,0);check(c.report().contains("evicted="));
        R1CRCA03Capture live=R1CRCA03Runtime.CAPTURE;live.reset();Selector s=new Selector();Object backing=((Input)s.input).backing;
        set("reelSelector",Selector.class.getField("selector"));set("reelInput",Selector.class.getField("input"));set("inputType",Input.class);set("inputBacking",Input.class.getField("backing"));
        set("reelStateInput",Selector.class.getField("state"));set("stateType",State.class);set("reelState",State.class.getField("media"));
        check(R1CRCA03Runtime.before(Kind.REELS,s,null,null)==null);live.start(true);
        R1CRCA03Runtime.Call outer=R1CRCA03Runtime.before(Kind.REELS,s,null,null);check(outer!=null);
        check(R1CRCA03Runtime.before(Kind.DATA,backing,0,null)==null);check(R1CRCA03Runtime.before(Kind.DATA,new Object(),R1CRCA03Bindings.DATA_KEY,null)==null);
        R1CRCA03Runtime.Call data=R1CRCA03Runtime.before(Kind.DATA,backing,R1CRCA03Bindings.DATA_KEY,null);check(data!=null);
        R1CRCA03Runtime.Call nested=R1CRCA03Runtime.before(Kind.DATA,backing,R1CRCA03Bindings.DATA_KEY,null);
        R1CRCA03Runtime.after(nested,true,true,backing,null);R1CRCA03Runtime.after(data,false,true,backing,null);
        s.selector=0;R1CRCA03Runtime.Call unrelated=R1CRCA03Runtime.before(Kind.REELS,s,null,null);check(R1CRCA03Runtime.before(Kind.DATA,backing,R1CRCA03Bindings.DATA_KEY,null)==null);R1CRCA03Runtime.after(unrelated,null,true,s,null);s.selector=1;
        R1CRCA03Runtime.Call config=R1CRCA03Runtime.before(Kind.CONFIG,new Object(),R1CRCA03Bindings.CONFIG_KEY,null);check(config!=null);R1CRCA03Runtime.after(config,true,true,null,null);
        R1CRCA03Runtime.after(outer,new Object(),true,s,null);check(live.count(0,Site.REELS_UI)==1);check(live.count(0,Site.REELS_DATA)==1);check(live.bucket(0,Site.REELS_DATA,1)==1);check(live.bucket(0,Site.REELS_CONFIG,0)==1);
        outer=R1CRCA03Runtime.before(Kind.REELS,s,null,null);R1CRCA03Runtime.after(outer,null,false,s,null);check(live.count(0,Site.REELS_UI)==1);check(R1CRCA03Runtime.before(Kind.DATA,backing,R1CRCA03Bindings.DATA_KEY,null)==null);
        outer=R1CRCA03Runtime.before(Kind.REELS,s,null,null);live.stop();live.confirmSwitch();live.start(true);R1CRCA03Runtime.after(outer,null,true,s,null);check(live.count(1,Site.REELS_UI)==0);
        check(R1CRCA03Runtime.before(Kind.CACHE,null,m,new int[4097])==null);check(R1CRCA03Runtime.before(Kind.CACHE,null,m,new int[]{0})==null);
        check(R1CRCA03Bindings.supports(R1CRCA03Bindings.VERSION,R1CRCA03Bindings.VERSION_CODE));check(!R1CRCA03Bindings.supports(R1CRCA03Bindings.VERSION,1));check(!R1CRCA03Bindings.supports("455",R1CRCA03Bindings.VERSION_CODE));
        check(R1CRCA03Bindings.attest(new File("nonexistent")).equals("APK_SIZE_MISMATCH"));
        R1CRCA03Runtime.request(R1CRCA03Bindings.VERSION,R1CRCA03Bindings.VERSION_CODE,null,null,null,false);check(R1CRCA03Runtime.status().contains("MISSING_INPUT_RETRY_AVAILABLE"));check(R1CRCA03Runtime.shouldRequest(true));
        if(args.length==1){check(R1CRCA03Bindings.attest(new File(args[0])).equals("ATTESTED"));R1CRCA03Runtime.request(R1CRCA03Bindings.VERSION,R1CRCA03Bindings.VERSION_CODE,args[0],R1CRCA03FlowSmoke.class.getClassLoader(),(method,kind,id)->{throw new AssertionError("unexpected binding");},true);long end=System.nanoTime()+20_000_000_000L;while(!R1CRCA03Runtime.shouldRequest(true)&&System.nanoTime()<end)Thread.sleep(20);check(R1CRCA03Runtime.status().contains("PREPARATION_FAILED_ClassNotFoundException_RETRY_AVAILABLE"));check(!R1CRCA03Runtime.ready());}
        System.out.println("INA_RCA03_FLOW_PASS="+checks);
    }
}
