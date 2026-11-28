package com.hbm_m.recipe;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Shared finite-inventory allocation. Overlapping tags cannot spend a stack twice. */
public final class InventoryRequirementAllocator {
    private InventoryRequirementAllocator() {}
    public static int maxCrafts(int[] available,int[] required,boolean[][] accepts,int limit) {
        if(limit<0||limit>64)throw new IllegalArgumentException("Invalid craft limit");
        int low=0,high=limit;
        while(low<high){int mid=(low+high+1)/2;if(plan(available,required,accepts,mid)!=null)low=mid;else high=mid-1;}
        return low;
    }
    /** Returns total withdrawal per slot, without modifying any input. Null means no complete allocation. */
    public static int[] plan(int[] available,int[] required,boolean[][] accepts,int crafts) {
        if(crafts<0||crafts>64||available.length>128||required.length>128||accepts.length!=available.length)
            throw new IllegalArgumentException("Invalid inventory allocation dimensions");
        int sink=available.length+required.length+1;var graph=new Network(sink+1);
        Edge[] supplies=new Edge[available.length];long demand=0;
        for(int i=0;i<required.length;i++){
            if(required[i]<=0||required[i]>1_000_000)throw new IllegalArgumentException("Invalid ingredient count");
            long needed=(long)required[i]*crafts;demand+=needed;
            graph.add(1+available.length+i,sink,needed);
        }
        for(int slot=0;slot<available.length;slot++){
            if(available[slot]<0||accepts[slot].length!=required.length)throw new IllegalArgumentException("Invalid slot");
            supplies[slot]=graph.add(0,1+slot,available[slot]);
            for(int req=0;req<required.length;req++)if(accepts[slot][req])graph.add(1+slot,1+available.length+req,available[slot]);
        }
        if(graph.flow(0,sink)!=demand)return null;
        int[] result=new int[available.length];
        for(int i=0;i<result.length;i++)result[i]=(int)(available[i]-supplies[i].capacity);
        return result;
    }
    private static final class Edge {
        final int to,reverse;long capacity;
        Edge(int to,int reverse,long capacity){this.to=to;this.reverse=reverse;this.capacity=capacity;}
    }
    private static final class Network {
        final List<Edge>[] edges;final int[] levels,next;
        @SuppressWarnings("unchecked") Network(int size){edges=new List[size];for(int i=0;i<size;i++)edges[i]=new ArrayList<>();levels=new int[size];next=new int[size];}
        Edge add(int from,int to,long capacity){var a=new Edge(to,edges[to].size(),capacity);var b=new Edge(from,edges[from].size(),0);edges[from].add(a);edges[to].add(b);return a;}
        boolean layer(int source,int sink){Arrays.fill(levels,-1);int[] queue=new int[edges.length];int head=0,tail=0;queue[tail++]=source;levels[source]=0;
            while(head<tail){int at=queue[head++];for(var e:edges[at])if(e.capacity>0&&levels[e.to]<0){levels[e.to]=levels[at]+1;queue[tail++]=e.to;}}
            return levels[sink]>=0;
        }
        long push(int at,int sink,long amount){if(at==sink)return amount;
            for(;next[at]<edges[at].size();next[at]++){var e=edges[at].get(next[at]);if(e.capacity<=0||levels[e.to]!=levels[at]+1)continue;
                long sent=push(e.to,sink,Math.min(amount,e.capacity));if(sent>0){e.capacity-=sent;edges[e.to].get(e.reverse).capacity+=sent;return sent;}}
            return 0;
        }
        long flow(int source,int sink){long total=0;while(layer(source,sink)){Arrays.fill(next,0);long sent;while((sent=push(source,sink,Long.MAX_VALUE))>0)total+=sent;}return total;}
    }
}
