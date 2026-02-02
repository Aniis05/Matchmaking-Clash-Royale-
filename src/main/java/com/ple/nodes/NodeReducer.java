package com.ple.nodes;

import java.io.IOException;

import org.apache.hadoop.io.Text;
import org.apache.hadoop.mapreduce.Reducer;

public class NodeReducer extends Reducer<Text, Text, Text, Text> {

    @Override
    protected void reduce(Text key, Iterable<Text> values, Context context) throws IOException, InterruptedException {
        long total = 0;
        long wins = 0;

        for (Text v : values) {
            String[] parts = v.toString().split(",");
            if (parts.length == 2) {
                total += Long.parseLong(parts[0]);
                wins += Long.parseLong(parts[1]);
            }
        }

        int deckSize = key.getLength() / 2;
        context.write(new Text(key + "\t" + total + "\t" + wins), new Text(""));
    }
}
