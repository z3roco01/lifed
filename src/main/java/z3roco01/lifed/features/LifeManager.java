package z3roco01.lifed.features;

import net.minecraft.ChatFormatting;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.GameType;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.TeamColor;
import org.jspecify.annotations.Nullable;
import z3roco01.lifed.Lifed;
import z3roco01.lifed.config.ConfigFiles;
import z3roco01.lifed.util.*;
import z3roco01.lifed.util.player.PlayerUtil;
import z3roco01.lifed.util.player.ScoreboardUtil;
import z3roco01.lifed.util.player.TeamUtil;
import z3roco01.lifed.util.player.TitleUtil;

import java.util.Collection;
import java.util.Random;

/**
 * Handles the scoreboards to keep track of lives
 */
public class LifeManager {
    @Nullable
    public static Objective LIVES_OBJECTIVE = null;
    public static PlayerTeam FOUR_PLUS_TEAM = null;
    public static PlayerTeam THREE_TEAM = null;
    public static PlayerTeam TWO_TEAM = null;
    public static PlayerTeam ONE_TEAM = null;
    public static PlayerTeam ZERO_TEAM = null;

    public static void init() {
        initializeScoreboard();
        initializeTeams();
    }

    /**
     * Creates the scoreboard that keeps track of lives
     */
    private static void initializeScoreboard() {
        // if there is no server we cant do anything
        if(Lifed.server == null) return;

        // create an objective to keep track of lives
        LIVES_OBJECTIVE = ScoreboardUtil.createObjective("lives");
    }

    /**
     * Create the teams for each life group
     */
    private static void initializeTeams() {
        // letters at the start of team names so they appear in the correct order based on number of lives
        FOUR_PLUS_TEAM = TeamUtil.createTeam("a_four_lives", TeamColor.DARK_GREEN);
        THREE_TEAM = TeamUtil.createTeam("b_three_lives", TeamColor.GREEN);
        TWO_TEAM = TeamUtil.createTeam("c_two_lives", TeamColor.YELLOW);
        ONE_TEAM = TeamUtil.createTeam("d_one_life", TeamColor.RED);
        ZERO_TEAM = TeamUtil.createTeam("e_zero_lives", TeamColor.GRAY);
    }

    /**
     * Handles the de-initialization of things like teams
     */
    public static void fini() {
        finiTeams();
    }

    private static void finiTeams() {
        TeamUtil.removeTeam(FOUR_PLUS_TEAM);
        TeamUtil.removeTeam(THREE_TEAM);
        TeamUtil.removeTeam(TWO_TEAM);
        TeamUtil.removeTeam(ONE_TEAM);
        TeamUtil.removeTeam(ZERO_TEAM);
    }

    /**
     * Increments the players lives by one
     * @param player the player to add a life to
     */
    public static void addLife(ServerPlayer player) {
       int curLives = getLives(player);
       setLives(player, curLives+1);

       // play level up indicator everytime someone is given a life
       player.playSound(SoundEvents.PLAYER_LEVELUP, 1, 1);

       // if the player has gone from 0 lives to above 0, set them to survival
       if(curLives <= 0 && getLives(player) > 0)
           player.setGameMode(GameType.SURVIVAL);
    }

    /**
     * Decrements a players lives by one, and puts a player into spectator if <=0 lives
     * @param player the player to decrement from
     */
    public static void removeLife(ServerPlayer player) {
        int curLives = getLives(player);
        setLives(player, curLives-1);

    }

    /**
     * Gets how many lives a player currently has
     * @param player the player
     * @return the amount of lives
     */
    public static int getLives(ServerPlayer player) {
        return ScoreboardUtil.getScore(LIVES_OBJECTIVE, player);
    }

    /**
     * Sets a players current lives to a new value
     * @param player the player
     * @param lives the new life count for the player
     */
    public static void setLives(ServerPlayer player, int lives) {
        if(ConfigFiles.gameplay.logEvents)
            LoggingUtil.log(player.getPlainTextName() + " is now at " + lives + " lives !");

        ScoreboardUtil.setScore(LIVES_OBJECTIVE, player, lives);
        updateTeam(player);

        // if the player is too low on lives, put them in spectator
        if(getLives(player) <= 0)
            player.setGameMode(GameType.SPECTATOR);
        else if(player.gameMode() == GameType.SPECTATOR) // if a player went from 0 lives, to a higher value, give them survival
            player.setGameMode(GameType.SURVIVAL);
    }

    /**
     * lookups the colour for the passed amount of lives
     * @param lives the current number of lives
     * @return the ChatFormatting colour of the lives
     */
    public static ChatFormatting getLifeColour(int lives) {
        ChatFormatting colour = ChatFormatting.GRAY;

        if(lives > 0) {
            colour = switch (lives) {
                case 1 -> ChatFormatting.RED;
                case 2 -> ChatFormatting.YELLOW;
                case 3 -> ChatFormatting.GREEN;
                default -> // everything > 3 is dark green ( < 0 is ignored by if statement )
                        ChatFormatting.DARK_GREEN;
            };
        }

        return colour;
    }

    /**
     * returns a formatting string that will give the colour for their current lives
     * @param lives current lives
     * @return a string containing a selection sign and the proper format character
     */
    public static String getLifeFormatString(int lives) {
        String format = "§";

        // ignore less than 0, to be done in another case
        if(lives > 0) {
            format += switch(lives) {
                case 1 -> "c";
                case 2 -> "e";
                case 3 -> "a";
                default -> // anything more than 3 is dark green
                    "2";
            };
        }else { // <= 0 lives
            format += "7";
        }

        return format;
    }

    /**
     * Gets the correct team for the player based on their lives
     * @param player the player
     * @return the Team object for the players current lives
     */
    public static PlayerTeam getTeam(ServerPlayer player) {
        int lives = LifeManager.getLives(player);

        // if it is < 0 return zero lives team, so that the default case of lives will trigger >= 4
        if(lives <= 0)
            return ZERO_TEAM;
        return switch (lives) {
            case 1 -> ONE_TEAM;
            case 2 -> TWO_TEAM;
            case 3 -> THREE_TEAM;
            default -> FOUR_PLUS_TEAM;
        };
    }

    /**
     * Gets the current life colour of a player
     * @param player the player to look up
     * @return the colour in ChatFormatting
     */
    public static ChatFormatting getLifeColour(ServerPlayer player) {
        int curLives = getLives(player);
        return getLifeColour(curLives);
    }

    /**
     * Handles the gifting of a life from one person to another
     * @param gifter the person who the life is taken from
     * @param recipient the person who gets the life
     * @return true if the life was successfully given, false otherwise
     */
    public static boolean giftLife(ServerPlayer gifter, ServerPlayer recipient) {
        if(gifter == recipient)
            return false;

        int curLives = LifeManager.getLives(gifter);

        // if the gifter has 2 or less lives, dont let them gift
        if(curLives <= 2)
            return false;
        // cannot resurect
        if(LifeManager.getLives(recipient) < 1)
            return false;

        if(ConfigFiles.gameplay.logEvents)
            Lifed.LOGGER.info(gifter.getPlainTextName() + " gave a life to " + recipient.getPlainTextName());

        LifeManager.removeLife(gifter);
        LifeManager.addLife(recipient);

        // show titles informing each person what happened
        TitleUtil.sendTitle(gifter, "You gifted " + recipient.getPlainTextName() + " a life !",
                ChatFormatting.GREEN);
        TitleUtil.sendTitle(recipient, gifter.getPlainTextName() + " gifted you a life !",
                ChatFormatting.GREEN);

        recipient.playSound(SoundEvents.PLAYER_LEVELUP);
        PlayerUtil.playTotemAnimation(gifter);

        return true;
    }

    /**
     * Returns the format string for the players life colour ( §7 )
     * @param player
     */
    public static String getLifeFormatString(ServerPlayer player) {
        int lives = LifeManager.getLives(player);

        return getLifeFormatString(lives);
    }

    /**
     * Randomizes the lives of the players in the list from 2 to 6 lives
     * @param players collection of players being randomized
     */
    public static void randomizePlayers(Collection<ServerPlayer> players) {
        randomizePlayers(players, 2, 6);
    }

    /**
     * Randomize the lives of passed players between min and max ( inclusive
     * @param players the players to randomize
     * @param min the minimum amount of lives
     * @param max the maximum amount of lives
     */
    public static void randomizePlayers(Collection<ServerPlayer> players, int min, int max) {
        // cant execute without a server
        if(Lifed.server == null) return;

        // create a random object, to get random life values, should maybe use world random but wtv
        Random random = new Random();

        // for each player, give them a random amount of lives
        for (ServerPlayer player : players) {
            // +2 since the nextInt function is 0 to arg inclusive
            int lives = random.nextInt(min, max+1);
            LifeManager.setLives(player, lives);

            // show them how many they got
            TitleUtil.sendTitle(player, "You get " + getLifeFormatString(lives) + lives + "§r lives !", ChatFormatting.GREEN);
        }
    }

    /**
     * Puts the passed player in the correct team for their life count
     * @param player the player to update
     */
    public static void updateTeam(ServerPlayer player) {
        TeamUtil.addPlayerToTeam(player, getTeam(player));
    }
}
