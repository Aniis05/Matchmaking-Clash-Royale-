package com.ple.edges;

import org.apache.hadoop.io.Text;
import org.apache.hadoop.mapreduce.Reducer;

import java.io.IOException;

public class EdgeReducer extends Reducer<Text, Text, Text, Text> {

    @Override
    protected void reduce(Text key, Iterable<Text> values, Context context) throws IOException, InterruptedException {
        long totalMatches = 0;
        long totalWins = 0;

        for (Text v : values) {
            String[] parts = v.toString().split(",");
            if (parts.length == 2) {
                totalMatches += Long.parseLong(parts[0]);
                totalWins += Long.parseLong(parts[1]);
            }
        }

        if (totalMatches >= 1) { // keep edges with at least 1 occurrence
            context.write(key, new Text(totalMatches + ";" + totalWins));
        }
    }
}
