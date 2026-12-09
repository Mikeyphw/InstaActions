package com.mikeyphw.instaactions;

import java.util.Arrays;
import java.util.ArrayDeque;
import java.util.Iterator;
import java.lang.ref.WeakReference;

/** Single process-local A1/B/A2 state machine. All evidence is primitive,
 * bounded, and generation-bound. Account labels are manual, never identities. */
final class R1CRCA03Capture {
    enum Stage { A1_READY, A1_LIVE, B_SWITCH, B_READY, B_LIVE,
        A2_SWITCH, A2_READY, A2_LIVE, COMPLETE }
    enum Site { REELS_UI, REELS_DATA, REELS_CONFIG, REELS_FALLBACK,
        REELS_INPUT, REELS_STATE, REELS_SINGLETON_REASON, FEED_UI, FEED_DATA, FEED_CONFIG,
        COUNT_UI, COUNT_DATA, MODEL_READ, CACHE_REFRESH, MENU_SOURCE, PAGER }
    static final int LIMIT = 4096, MAX_OBJECTS=256, MAX_TIMELINE=112;
    static final String[] LABELS = {"A1", "B", "A2"};
    static final class Ticket {
        final int pass;
        final long generation;
        private Ticket(int pass,long generation){this.pass=pass;this.generation=generation;}
    }
    private static final class Slot {
        final WeakReference<Object> object;int value;
        Slot(Object ref,int v){object=new WeakReference<>(ref);value=v;}
    }
    private static final class Pass {
        final int[][] values=new int[Site.values().length][4];
        final int[] dropped=new int[Site.values().length];
        final ArrayDeque<Slot> objects=new ArrayDeque<>();
        final ArrayDeque<String> timeline=new ArrayDeque<>();
        int matched,mismatched,evicted,trimmed;long ordinal;
        boolean stopped;
        void clear(){for(int[] row:values)Arrays.fill(row,0);Arrays.fill(dropped,0);objects.clear();timeline.clear();matched=mismatched=evicted=trimmed=0;ordinal=0;stopped=false;}
        int events(Site site){int sum=0;for(int n:values[site.ordinal()])sum+=n;return sum;}
        void add(Site site,int bucket){int s=site.ordinal();if(events(site)>=LIMIT){if(dropped[s]<Integer.MAX_VALUE)dropped[s]++;return;}values[s][bucket]++;
            if(timeline.size()>=MAX_TIMELINE){timeline.removeFirst();trimmed++;}
            timeline.addLast("#"+(++ordinal)+" "+site+"="+bucket);
        }
    }
    private final Pass[] passes={new Pass(),new Pass(),new Pass()};
    private volatile Stage stage=Stage.A1_READY;
    private long generation;
    Stage stage(){return stage;}
    boolean recording(){Stage s=stage;return s==Stage.A1_LIVE||s==Stage.B_LIVE||s==Stage.A2_LIVE;}
    synchronized int active(){switch(stage){case A1_LIVE:return 0;case B_LIVE:return 1;case A2_LIVE:return 2;default:return -1;}}
    synchronized Ticket ticket(){int p=active();return p<0?null:new Ticket(p,generation);}
    private boolean current(Ticket t){return t!=null && t.generation==generation && t.pass==active();}
    synchronized boolean isCurrent(Ticket t){return current(t);}
    synchronized String start(boolean ready){
        if(stage!=Stage.A1_READY && stage!=Stage.B_READY && stage!=Stage.A2_READY)return "Start refused: finish the current step first.";
        if(!ready)return "Start refused: core Reels observer not ready. See preparation status.";
        stage=stage==Stage.A1_READY?Stage.A1_LIVE:stage==Stage.B_READY?Stage.B_LIVE:Stage.A2_LIVE;
        generation++;return "Recording "+LABELS[active()]+". Open the same public Reel and swipe.";
    }
    synchronized String stop(){
        int p=active();if(p<0)return "No pass is recording.";
        if(passes[p].events(Site.REELS_UI)==0)return "No completed Reels samples yet. Keep recording, or discard and retry this pass.";
        passes[p].stopped=true;passes[p].objects.clear();generation++;
        stage=p==0?Stage.B_SWITCH:p==1?Stage.A2_SWITCH:Stage.COMPLETE;
        return LABELS[p]+" saved; "+(p==2?"comparison complete.":"switch account manually, then confirm.");
    }
    synchronized String confirmSwitch(){
        if(stage==Stage.B_SWITCH){stage=Stage.B_READY;return "B switch manually confirmed. Identity not verified.";}
        if(stage==Stage.A2_SWITCH){stage=Stage.A2_READY;return "Return to A manually confirmed. Identity not verified.";}
        return "Switch confirmation refused in this step.";
    }
    synchronized String discard(){
        int p=active();if(p<0)return "No active pass to discard.";
        passes[p].clear();generation++;stage=p==0?Stage.A1_READY:p==1?Stage.B_READY:Stage.A2_READY;
        return "Discarded "+LABELS[p]+" only. Earlier completed passes preserved.";
    }
    synchronized void reset(){generation++;stage=Stage.A1_READY;for(Pass p:passes)p.clear();}
    synchronized void record(Ticket t,Site site,int bucket){if(current(t)&&site!=null&&bucket>=0&&bucket<4)passes[t.pass].add(site,bucket);}
    /** Atomic successful native call result and its bounded predicate observations. */
    synchronized void frame(Ticket t,Site result,int bucket,int[][] observations){
        if(!current(t))return;
        Pass p=passes[t.pass];p.add(result,bucket);
        for(Site site:Site.values())for(int b=0;b<4;b++){
            int count=Math.min(16,Math.max(0,observations[site.ordinal()][b]));
            for(int n=0;n<count;n++)p.add(site,b);
        }
    }
    synchronized void model(Ticket t,Object receiver,boolean refresh,int bucket){
        if(!current(t)||bucket<0||bucket>3)return;
        Pass p=passes[t.pass];Site site=refresh?Site.CACHE_REFRESH:Site.MODEL_READ;
        if(p.events(site)>=LIMIT){p.add(site,bucket);return;}p.add(site,bucket);
        if(receiver==null||bucket==3)return;
        Slot found=null;
        for(Iterator<Slot> it=p.objects.iterator();it.hasNext();){Slot slot=it.next();Object ref=slot.object.get();if(ref==null)it.remove();else if(ref==receiver)found=slot;}
        if(refresh){if(found!=null)found.value=bucket;else{
            if(p.objects.size()>=MAX_OBJECTS){p.objects.removeFirst();p.evicted++;}
            p.objects.addLast(new Slot(receiver,bucket));
        }}else if(found!=null){p.matched++;if(found.value!=bucket)p.mismatched++;}
    }
    static int bool(Object v){return Boolean.TRUE.equals(v)?0:Boolean.FALSE.equals(v)?1:v==null?2:3;}
    synchronized int count(int pass,Site site){return passes[pass].events(site);}
    synchronized int bucket(int pass,Site site,int index){return passes[pass].values[site.ordinal()][index];}
    synchronized String report(){
        StringBuilder b=new StringBuilder("RCA03 IG459 READ-ONLY A1/B/A2\nACCOUNT_IDENTITY=MANUAL_UNVERIFIED SAME_REEL=UNVERIFIED SERVER_ORIGIN=UNVERIFIED ACTIONS=OFF\nSTAGE=").append(stage).append('\n');
        for(int p=0;p<3;p++){
            b.append("\nPASS ").append(LABELS[p]).append(" complete=").append(passes[p].stopped).append('\n');
            for(Site s:Site.values()){
                int[] r=passes[p].values[s.ordinal()];
                b.append(s).append(" samples=").append(passes[p].events(s)).append(" buckets=").append(Arrays.toString(r)).append(" capped=").append(passes[p].dropped[s.ordinal()]).append('\n');
            }
            b.append("SAME_WEAK_MODEL_POST_REFRESH_READS=").append(passes[p].matched).append(" mismatched=").append(passes[p].mismatched).append(" evicted=").append(passes[p].evicted).append('\n');
            b.append("TIMELINE_LAST=").append(passes[p].timeline.size()).append(" dropped=").append(passes[p].trimmed).append('\n');
            for(String event:passes[p].timeline)b.append(event).append('\n');
        }
        boolean enough=stage==Stage.COMPLETE,replicated=enough;
        for(int p=0;p<3;p++){
            int[] r=passes[p].values[Site.REELS_DATA.ordinal()];
            if(r[0]+r[1]<3)enough=false;
            if(p==1?r[0]<=r[1]:r[1]<=r[0])replicated=false;
        }
        b.append("REELS_DATA_ABA=").append(!enough?"INSUFFICIENT_COMPLETED_SAMPLES":replicated?"REPLICATED_MANUAL_ASSOCIATION":"NOT_REPLICATED").append(" NOT_CAUSALITY\n");
        b.append("Boolean buckets=true,false,null,other; REELS_UI=singleton,payload,null,other; REELS_INPUT/STATE=present,missing,unknown,other; REELS_SINGLETON_REASON=missing-input/state,observed-negative,unresolved,other; MENU_SOURCE=clips-tab,feed-family,other,unknown; FEED_UI/COUNT_UI/PAGER=non-null,other,null,unknown.\n");
        b.append("MODEL_READ and CACHE_REFRESH correlate only on a bounded weak identical model reference within one pass, never same-Reel or server-source proof. Zero samples means NOT OBSERVED. Volatile captures are lost if Instagram process exits.\n");
        return b.toString();
    }
}
