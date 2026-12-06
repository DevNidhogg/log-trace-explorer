import java.io.*;import java.nio.file.*;import java.util.*;import java.util.regex.*;
final class Engine {
 record Event(String source,int line,String time,String level,String trace,String message){}
 static final Pattern LEVEL=Pattern.compile("(?i)\\b(TRACE|DEBUG|INFO|WARN(?:ING)?|ERROR|FATAL)\\b"), TIME=Pattern.compile("^\\s*(\\d{4}-\\d{2}-\\d{2}[ T]\\d{2}:\\d{2}:\\d{2}(?:[.,]\\d+)?(?:Z|[+-]\\d{2}:?\\d{2})?)"), ID=Pattern.compile("(?i)\\b(?:trace[_-]?id|request[_-]?id|correlation[_-]?id)[\"']?\\s*[:=]\\s*[\"']?([A-Za-z0-9._:-]{1,160})");
 static List<Event> parse(List<String> lines){return parse(lines,"input");}
 static List<Event> parse(List<String> lines,String source){List<Event> out=new ArrayList<>();for(int i=0;i<lines.size();i++){String s=lines.get(i);Matcher a=TIME.matcher(s),b=LEVEL.matcher(s),c=ID.matcher(s);out.add(new Event(source,i+1,a.find()?a.group(1):"",b.find()?b.group(1).toUpperCase(Locale.ROOT).replace("WARNING","WARN"):"OTHER",c.find()?c.group(1):"",s));}return List.copyOf(out);}
 static List<Event> read(Path p)throws IOException{if(Files.size(p)>40_000_000)throw new IOException("Maximum input size: 40 MB");try(var stream=Files.lines(p)){return parse(stream.limit(250001).toList(),p.toAbsolutePath().normalize().toString());}}
 static List<Event> merge(List<Event> old,List<Event> incoming){Set<String> sources=new HashSet<>();for(Event e:incoming)sources.add(e.source);List<Event> out=new ArrayList<>();for(Event e:old)if(!sources.contains(e.source))out.add(e);out.addAll(incoming);if(out.size()>250000)throw new IllegalArgumentException("Maximum 250,000 lines across sources");return List.copyOf(out);}
 static List<Event> filter(List<Event> events,String level,String q,String id){String lower=q.toLowerCase(Locale.ROOT);return events.stream().filter(e->(level.equals("ALL")||e.level.equals(level))&&(id.isBlank()||e.trace.equals(id))&&(lower.isBlank()||e.message.toLowerCase(Locale.ROOT).contains(lower))).toList();}
 static Map<String,Integer> count(List<Event> a){Map<String,Integer> m=new LinkedHashMap<>();for(Event e:a)m.merge(e.level,1,Integer::sum);return m;}
}
