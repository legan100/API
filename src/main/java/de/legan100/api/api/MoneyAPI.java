
package de.legan100.api.api;

import de.legan100.api.utils.MySQL;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.UUID;
import java.util.ArrayList;
import java.util.List;

public class MoneyAPI {

    private static final int MAX_MONEY = 999999999;

    public int getMoney(String uuid) {
        String sql = "SELECT money FROM moneyTable WHERE UUID = ?";
        try (PreparedStatement st = MySQL.con.prepareStatement(sql)) {
            st.setString(1, uuid);
            try (ResultSet rs = st.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt("money");
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return -1;
    }

    public boolean isRegistered(UUID uuid) {
        return getMoney(uuid.toString()) != -1;
    }

    public boolean setMoney(UUID uuid, int money) {
        if (money < 0 || money > MAX_MONEY) {
            return false;
        }

        String sql = "INSERT INTO moneyTable (UUID, money) VALUES (?, ?) ON DUPLICATE KEY UPDATE money = VALUES(money)";
        try (PreparedStatement st = MySQL.con.prepareStatement(sql)) {
            st.setString(1, uuid.toString());
            st.setInt(2, money);
            st.executeUpdate();
            return true;
        } catch (SQLException e) {
            e.printStackTrace();
        }

        return false;
    }

    public boolean addMoney(UUID uuid, int money) {
        if (money <= 0) return false;

        int current = getMoney(uuid.toString());

        if (current < 0 || money > MAX_MONEY - current) {
            return false;
        }

        return setMoney(uuid, current + money);
    }

    public boolean removeMoney(UUID uuid, int money) {
        if (money <= 0) return false;
        int current = getMoney(uuid.toString());
        if (current < money || current < 0) {
            return false;
        }
        return setMoney(uuid, current - money);
    }

    public boolean hasMoney(UUID uuid, int money) {
        if (money < 0) return false;
        int current = getMoney(uuid.toString());
        return current >= money;
    }

    public boolean resetMoney(UUID uuid) {
        return setMoney(uuid, 0);
    }

    public String getFormattedMoney(UUID uuid) {
        int money = getMoney(uuid.toString());
        if (money < 0) return "Unbekannt";
        return String.format("%,d €", money);
    }

    public boolean pay(UUID from, UUID to, int money) {
        if (money <= 0 || from.equals(to)) return false;
        try {
            MySQL.con.setAutoCommit(false);
            int senderMoney = getMoney(from.toString());
            int receiverMoney = getMoney(to.toString());

            if (senderMoney < money || senderMoney < 0 ||
                    receiverMoney < 0 ||
                    money > MAX_MONEY - receiverMoney) {

                MySQL.con.rollback();
                return false;
            }

            String sql = "UPDATE moneyTable SET money = ? WHERE UUID = ?";

            try (PreparedStatement st = MySQL.con.prepareStatement(sql)) {
                st.setInt(1, senderMoney - money);
                st.setString(2, from.toString());
                st.executeUpdate();

                st.setInt(1, receiverMoney + money);
                st.setString(2, to.toString());
                st.executeUpdate();
            }

            MySQL.con.commit();
            return true;

        } catch (SQLException e) {
            try {
                MySQL.con.rollback();
            } catch (SQLException ignored) {}

            e.printStackTrace();
            return false;

        } finally {
            try {
                MySQL.con.setAutoCommit(true);
            } catch (SQLException ignored) {}
        }
    }

    // Geld multiplizieren
    public boolean multiplyMoney(UUID uuid, double multiplier) {
        if (multiplier < 0 || Double.isNaN(multiplier) ||
                Double.isInfinite(multiplier)) {
            return false;
        }

        int current = getMoney(uuid.toString());

        if (current < 0) return false;

        double result = current * multiplier;

        if (result > MAX_MONEY) return false;

        return setMoney(uuid, (int) result);
    }

    // Top-Spieler abrufen
    public List<String> getTopPlayers(int limit) {
        List<String> players = new ArrayList<>();

        if (limit <= 0) return players;

        String sql = "SELECT UUID, money FROM moneyTable " +
                "ORDER BY money DESC LIMIT ?";

        try (PreparedStatement st = MySQL.con.prepareStatement(sql)) {
            st.setInt(1, limit);

            try (ResultSet rs = st.executeQuery()) {
                while (rs.next()) {
                    players.add(
                            rs.getString("UUID") + ":" + rs.getInt("money")
                    );
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }

        return players;
    }

    // Geld überprüfen und bei ungültigem Kontostand zurücksetzen
    public boolean checkMoney(UUID uuid) {
        int money = getMoney(uuid.toString());

        if (money < 0 || money > MAX_MONEY) {
            return resetMoney(uuid);
        }

        return true;
    }
}
