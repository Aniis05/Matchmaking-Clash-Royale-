package com.ple.nodes;

import java.net.URI;

import org.apache.hadoop.conf.Configuration;
import org.apache.hadoop.fs.Path;
import org.apache.hadoop.io.Text;
import org.apache.hadoop.mapreduce.Job;
import org.apache.hadoop.mapreduce.lib.input.TextInputFormat;
import org.apache.hadoop.mapreduce.lib.output.TextOutputFormat;

public class NodeJob {
    public static void main(String[] args) throws Exception {
        if (args.length != 3) {
            System.err.println("Usage: NodeJob <input> <whitelist> <output>");
            System.exit(1);
        }

        Configuration conf = new Configuration();
        conf.set("whitelist.filename", "whitelist.txt");

        Job job = Job.getInstance(conf, "Node Frequency Aggregation with Sub-Archetypes");
        job.setJarByClass(NodeJob.class);

        job.setMapperClass(NodeMapper.class);
        job.setReducerClass(NodeReducer.class);

        job.setMapOutputKeyClass(Text.class);
        job.setMapOutputValueClass(Text.class);

        job.setOutputKeyClass(Text.class);
        job.setOutputValueClass(Text.class);

        job.addCacheFile(new URI(args[1] + "#whitelist.txt"));

        TextInputFormat.addInputPath(job, new Path(args[0]));
        TextOutputFormat.setOutputPath(job, new Path(args[2]));

        System.exit(job.waitForCompletion(true) ? 0 : 1);
    }
}
