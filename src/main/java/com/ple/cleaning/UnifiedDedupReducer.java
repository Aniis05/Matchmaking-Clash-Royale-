package com.ple.cleaning;

import org.apache.hadoop.io.NullWritable;
import org.apache.hadoop.io.Text;
import org.apache.hadoop.mapreduce.Reducer;

import java.io.IOException;
import java.util.*;

public class UnifiedDedupReducer extends Reducer<Text, Text, Text, NullWritable> {

    private static class GameEntry implements Comparable<GameEntry> {
        long ts;
        String raw;

        GameEntry(long ts, String raw) {
            this.ts = ts;
            this.raw = raw;
        }

        @Override
        public int compareTo(GameEntry o) {
            int c = Long.compare(this.ts, o.ts);
            return c != 0 ? c : this.raw.compareTo(o.raw);
        }
    }

    private boolean keepDuplicatesOnly;

    @Override
    protected void setup(Context context) {
        String mode = context.getConfiguration().get("dedup.mode", "clean");
        keepDuplicatesOnly = mode.equalsIgnoreCase("duplicates");
    }

    @Override
    protected void reduce(Text key, Iterable<Text> values, Context context)
            throws IOException, InterruptedException {

        List<GameEntry> entries = new ArrayList<>();

        for (Text v : values) {
            String s = v.toString();
            int sep = s.indexOf('|');
            if (sep < 0) continue;

            try {
                long ts = Long.parseLong(s.substring(0, sep));
                String line = s.substring(sep + 1);
                entries.add(new GameEntry(ts, line));
            } catch (NumberFormatException ignored) {}
        }

        if (entries.isEmpty()) return;

        Collections.sort(entries);

        Set<String> seen = new HashSet<>();
        GameEntry reference = entries.get(0);

        if (!keepDuplicatesOnly) {
            context.write(new Text(reference.raw), NullWritable.get());
        }

        seen.add(reference.raw);

        for (int i = 1; i < entries.size(); i++) {
            GameEntry e = entries.get(i);

            boolean exact = seen.contains(e.raw);
            boolean sameGame = Math.abs(e.ts - reference.ts) <= 5;

            if (exact) {
                context.getCounter(CleanMapper.Validation.EXACT_DUPLICATE).increment(1);
                if (keepDuplicatesOnly) {
                    context.write(new Text(e.raw), NullWritable.get());
                }
            } else if (sameGame) {
                context.getCounter(CleanMapper.Validation.SAME_GAME_DUPLICATE).increment(1);
                if (keepDuplicatesOnly) {
                    context.write(new Text(e.raw), NullWritable.get());
                }
                seen.add(e.raw);
            } else {
                reference = e;
                seen.clear();
                seen.add(e.raw);

                if (!keepDuplicatesOnly) {
                    context.write(new Text(e.raw), NullWritable.get());
                }
            }
        }
    }
}
