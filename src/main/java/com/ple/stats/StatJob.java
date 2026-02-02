package com.ple.stats;

import java.io.BufferedReader;
import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Map;

import org.apache.hadoop.conf.Configuration;
import org.apache.hadoop.fs.Path;
import org.apache.hadoop.io.Text;
import org.apache.hadoop.mapreduce.Job;
import org.apache.hadoop.mapreduce.Mapper;
import org.apache.hadoop.mapreduce.Reducer;
import org.apache.hadoop.mapreduce.lib.input.TextInputFormat;
import org.apache.hadoop.mapreduce.lib.output.TextOutputFormat;

public class StatJob {

    public static class StatMapper extends Mapper<Object, Text, Text, Text> {
        private Map<String, NodeData> nodeMap = new HashMap<>();
        private long totalMatches = 0;

        @Override
        protected void setup(Context context) throws IOException {
            String nodesFile = context.getConfiguration().get("nodes.filename");
            try (BufferedReader reader = Files.newBufferedReader(Paths.get(nodesFile))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    String[] parts = line.split("\t");
                    if (parts.length >= 3) {
                        NodeData node = new NodeData(parts);
                        nodeMap.put(node.getArchetype(), node);
                        totalMatches += node.getTotalMatches(); // N_all
                    }
                }
            }
        }

        @Override
        protected void map(Object key, Text value, Context context) throws IOException, InterruptedException {
            String line = value.toString().trim();
            if (line.isEmpty() || !line.contains("\t")) return;

            String[] edgeParts = line.split("\t");
            if (edgeParts.length < 2) return;

            String[] srcDst = edgeParts[0].split(";");
            String[] countWin = edgeParts[1].split(";");

            if (srcDst.length != 2 || countWin.length < 2) return;

            String src = srcDst[0];
            String dst = srcDst[1];
            long obsCount = Long.parseLong(countWin[0]);
            long obsWin = Long.parseLong(countWin[1]);

            NodeData srcNode = nodeMap.get(src);
            NodeData dstNode = nodeMap.get(dst);

            if (srcNode == null || dstNode == null) return;

            double expected = (double) srcNode.getTotalMatches() * dstNode.getTotalMatches() / totalMatches;

            String output = String.format("%s;%s;%d;%d;%d,%d;%.1f",
                    src, dst, obsCount, obsWin,
                    srcNode.getTotalMatches(), dstNode.getTotalMatches(),
                    expected);

            context.write(new Text(output), new Text(""));
        }
    }

    public static class StatReducer extends Reducer<Text, Text, Text, Text> {
        @Override
        protected void reduce(Text key, Iterable<Text> values, Context context) throws IOException, InterruptedException {
            context.write(key, new Text(""));
        }
    }

    public static class NodeData {
        private final String archetype;
        private final long totalMatches;
        private final long wins;
        private final long losses;

        public NodeData(String[] parts) {
            this.archetype = parts[0];
            this.totalMatches = Long.parseLong(parts[1]);
            this.wins = Long.parseLong(parts[2]);
            this.losses = totalMatches - wins;
        }

        public String getArchetype() { return archetype; }
        public long getTotalMatches() { return totalMatches; }
        public long getWins() { return wins; }
        public long getLosses() { return losses; }
    }

    // Main job
    public static void main(String[] args) throws Exception {
        if (args.length != 3) {
            System.err.println("Usage: NodeEdgeStatJob <edges_input> <nodes_file> <output>");
            System.exit(1);
        }

        Configuration conf = new Configuration();
        conf.set("nodes.filename", args[1]);

        Job job = Job.getInstance(conf, "Node-Edge Stats Job");
        job.setJarByClass(StatJob.class);

        job.setMapperClass(StatMapper.class);
        job.setReducerClass(StatReducer.class);

        job.setOutputKeyClass(Text.class);
        job.setOutputValueClass(Text.class);

        TextInputFormat.addInputPath(job, new Path(args[0]));
        TextOutputFormat.setOutputPath(job, new Path(args[2]));

        // Distributed cache
        job.addCacheFile(new URI(args[1] + "#nodes.txt"));

        System.exit(job.waitForCompletion(true) ? 0 : 1);
    }
}
