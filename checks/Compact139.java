import java.util.*;
import com.dd3boh.outertune.models.MediaMetadata;
import com.dd3boh.outertune.models.MultiQueueObject;

// Run in a JDK 21 test JVM with release classes, Kotlin, Compose and Media3.
public class Compact139 {
 static MediaMetadata song(String id) {
    return new MediaMetadata(id,id,List.of(),120,null,null,null,null,null,null,null,null,null,null,false,null,false,0.1,-1);
 }
 public static void main(String[] args) {
    if (!Compact139.class.desiredAssertionStatus()) throw new AssertionError("Use -ea");
    Random rng=new Random(139L);
    for(int n=0;n<1000;n++) {
       int size=1+rng.nextInt(90), count=1+rng.nextInt(size);
       List<MediaMetadata> pool=new ArrayList<>(), queue=new ArrayList<>();
       List<Integer> order=new ArrayList<>();
       for(int i=0;i<count;i++)pool.add(song("track"+i));
       for(int i=0;i<size;i++){queue.add(pool.get(i%count));order.add(i);}
       Collections.shuffle(queue,rng);
       Collections.shuffle(order,rng);
       var before=queue.stream().map(MediaMetadata::getId).toList();
       int pos=rng.nextInt(size);
       var q=new MultiQueueObject(1L,"test",queue,false,pos,0L,0,null,0,0,true,0L);
       q.shufflePlayOrder(n%2==0,order);
       assert queue.stream().map(MediaMetadata::getId).toList().equals(before);
       var sorted=queue.stream().sorted(Comparator.comparingInt(MediaMetadata::getShuffleIndex)).toList();
       for(int i=0;i<size;i++) assert sorted.get(i).getShuffleIndex()==i;
       assert sorted.stream().limit(count).map(MediaMetadata::getId).distinct().count()==count;
       assert sorted.get(0)==queue.get(q.getQueuePos());
       if(n%2==0) assert sorted.get(0).getId().equals(before.get(pos));
    }
    System.out.println("PASS 1000 shuffle permutations including repeated IDs, shared entries and current song preservation");
 }
}
