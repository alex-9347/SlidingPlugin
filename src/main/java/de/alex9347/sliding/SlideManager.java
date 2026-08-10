package de.alex9347.sliding;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class SlideManager implements Runnable {

    private static final double MAX_SPEED = 0.45;
    private static final double FRICTION = 0.96;
    private static final double END_SPEED = 0.25;
    private static final double MAX_DISTANCE = 5.0;
    private static final double SPRINT_SPEED = 0.25;
    private static final double START_BOOST = 1.8;
    private static final double MIN_FOLLOW_RATIO = 0.4;
    private static final double GROUND_TOLERANCE = 0.8;
    private static final int GRACE_TICKS = 4;
    private static final int MAX_TICKS = 40;
    private static final int HISTORY_SIZE = 5;

    private final Map<UUID, SlideSession> sessions = new HashMap<>();
    private final Map<UUID, ArrayDeque<Location>> history = new HashMap<>();

    public void start(Player player) {
        if (sessions.containsKey(player.getUniqueId()) || !onGround(player)) {
            return;
        }
        Vector recent = recentMovement(player);
        double speed = recent.length() / (HISTORY_SIZE - 1);
        if (speed < SPRINT_SPEED) {
            return;
        }
        Vector direction = recent.normalize();
        double slideSpeed = Math.min(speed * START_BOOST, MAX_SPEED);
        sessions.put(player.getUniqueId(), new SlideSession(player.getLocation(), direction, slideSpeed));
        applyVelocity(player, direction, slideSpeed);
    }

    public void stop(Player player) {
        sessions.remove(player.getUniqueId());
    }

    public void remove(Player player) {
        UUID id = player.getUniqueId();
        sessions.remove(id);
        history.remove(id);
    }

    public boolean isSliding(Player player) {
        return sessions.containsKey(player.getUniqueId());
    }

    @Override
    public void run() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            ArrayDeque<Location> positions = history.computeIfAbsent(player.getUniqueId(), key -> new ArrayDeque<>());
            positions.addFirst(player.getLocation());
            while (positions.size() > HISTORY_SIZE) {
                positions.removeLast();
            }
        }
        sessions.entrySet().removeIf(entry -> {
            Player player = Bukkit.getPlayer(entry.getKey());
            SlideSession session = entry.getValue();
            if (player == null || !player.isOnline() || !player.isSneaking()
                    || !onGround(player) || player.isInWater() || player.isDead()) {
                return true;
            }
            session.ticks++;
            session.expected += session.speed;
            Location location = player.getLocation();
            session.moved += Math.hypot(location.getX() - session.lastX, location.getZ() - session.lastZ);
            session.lastX = location.getX();
            session.lastZ = location.getZ();
            if (session.ticks > GRACE_TICKS && session.moved < session.expected * MIN_FOLLOW_RATIO) {
                return true;
            }
            if (session.moved >= MAX_DISTANCE) {
                return true;
            }
            if (session.ticks >= MAX_TICKS) {
                return true;
            }
            session.speed *= FRICTION;
            if (session.speed < END_SPEED) {
                return true;
            }
            applyVelocity(player, session.direction, session.speed);
            return false;
        });
    }

    private Vector recentMovement(Player player) {
        ArrayDeque<Location> positions = history.get(player.getUniqueId());
        if (positions == null || positions.size() < 2) {
            return new Vector();
        }
        return positions.peekFirst().toVector().subtract(positions.peekLast().toVector()).setY(0);
    }

    private boolean onGround(Player player) {
        Location loc = player.getLocation();
        double distance = 0;
        while (distance <= GROUND_TOLERANCE) {
            Block block = loc.clone().subtract(0, distance, 0).getBlock();
            if (block.isSolid()) {
                return true;
            }
            distance += 0.35;
        }
        return false;
    }

    private void applyVelocity(Player player, Vector direction, double speed) {
        player.setVelocity(direction.clone().multiply(speed).setY(player.getVelocity().getY()));
    }

    private static final class SlideSession {
        private final Vector direction;
        private double speed;
        private double lastX;
        private double lastZ;
        private double moved;
        private double expected;
        private int ticks;

        private SlideSession(Location location, Vector direction, double speed) {
            this.direction = direction;
            this.speed = speed;
            this.lastX = location.getX();
            this.lastZ = location.getZ();
        }
    }
}