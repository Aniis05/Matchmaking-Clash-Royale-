package com.ple.nodes;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.apache.hadoop.io.LongWritable;
import org.apache.hadoop.io.Text;
import org.apache.hadoop.mapreduce.Mapper;

import com.google.gson.Gson;
import com.ple.model.GameRecord;
import com.ple.model.Player;
import com.ple.utils.DeckUtils;

public class NodeMapper extends Mapper<LongWritable, Text, Text, Text> {

    private static final Gson gson = new Gson();
    private Set<String> allowedArchetypes = new HashSet<>();

    @Override
    protected void setup(Context context) throws IOException {
        String whitelistFile = context.getConfiguration().get("whitelist.filename");
        if (whitelistFile != null) {
            try (BufferedReader reader = Files.newBufferedReader(Paths.get(whitelistFile))) {
                String line;
                int count = 0;
                while ((line = reader.readLine()) != null) {
                    allowedArchetypes.add(line.trim());
                    count++;
                }
                System.err.println("Loaded " + count + " archetypes from whitelist.");
            }
        }
    }

    @Override
    protected void map(LongWritable key, Text value, Context context) throws IOException, InterruptedException {
        String line = value.toString().trim();
        if (line.isEmpty()) return;

        GameRecord game;
        try {
            game = gson.fromJson(line, GameRecord.class);
        } catch (Exception e) { return; }

        if (game == null || game.getPlayers() == null || game.getPlayers().size() != 2) return;

        for (Player p : game.getPlayers()) {
            if (p.getDeck() != null && isValidDeck(p.getDeck())) {
                List<String> archetypes = DeckUtils.getArchetypesForPass1(p.getDeck());
                for (String arch : archetypes) {
                    if (allowedArchetypes.contains(arch)) {
                        String winFlag = p.isWon() ? "1" : "0";
                        context.write(new Text(arch), new Text("1," + winFlag));
                    }
                }
            }
        }
    }

    private boolean isValidDeck(String deck) {
        if (deck == null || deck.length() != 16) return false;
        for (int i = 0; i < 16; i++) {
            char c = deck.charAt(i);
            if (!((c >= '0' && c <= '9') || (c >= 'a' && c <= 'f') || (c >= 'A' && c <= 'F'))) return false;
        }
        return true;
    }
}
