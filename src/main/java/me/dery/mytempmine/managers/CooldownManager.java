package me.dery.mytempmine.managers;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class CooldownManager {

    private final Map<UUID, Long> cooldowns = new ConcurrentHashMap<>();

    /**
     * Define um cooldown para o jogador.
     * @param playerId UUID do jogador
     * @param seconds Tempo em segundos
     */
    public void setCooldown(UUID playerId, int seconds) {
        long expiry = System.currentTimeMillis() + (seconds * 1000L);
        cooldowns.put(playerId, expiry);
    }

    /**
     * Verifica se o jogador está em cooldown.
     * Se o tempo já passou, remove do mapa automaticamente (Lazy Cleanup).
     */
    public boolean isOnCooldown(UUID playerId) {
        Long expiry = cooldowns.get(playerId);
        if (expiry == null) return false;

        if (System.currentTimeMillis() < expiry) {
            return true;
        } else {
            cooldowns.remove(playerId);
            return false;
        }
    }

    /**
     * Retorna o tempo restante formatado (double com 1 casa decimal).
     */
    public double getRemainingSeconds(UUID playerId) {
        Long expiry = cooldowns.get(playerId);
        if (expiry == null) return 0.0;

        long diff = expiry - System.currentTimeMillis();
        if (diff <= 0) return 0.0;

        return diff / 1000.0;
    }
}