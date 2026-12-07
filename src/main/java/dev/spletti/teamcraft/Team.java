package dev.spletti.teamcraft;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.UUIDUtil;
import java.util.HashMap;
import java.util.Map;

public class Team {
    public record JoinRequest(UUID playerId, String playerName, long expiresAt) {}
    private String name;
    private UUID owner;
    private final List<UUID> members = new ArrayList<>();
    private final List<JoinRequest> joinRequests = new ArrayList<>();
    private final Map<String, String> memberNames = new HashMap<>();
    private final List<UUID> teamAdmins = new ArrayList<>();

    private static final Codec<JoinRequest> JOIN_REQUEST_CODEC =
        RecordCodecBuilder.create(instance ->
            instance.group(
                UUIDUtil.CODEC.fieldOf("playerId").forGetter(JoinRequest::playerId),
                Codec.STRING.optionalFieldOf("playerName", "").forGetter(JoinRequest::playerName),
                Codec.LONG.fieldOf("expiresAt").forGetter(JoinRequest::expiresAt)
            ).apply(instance, JoinRequest::new)
        );

        


    public Team(String name, UUID owner) {
        this.name = name;
        this.owner = owner;
        this.members.add(owner);
        this.color = "white";
    }

    public String getName() {
        return name;
    }

    public UUID getOwner() {
        return owner;
    }

    public List<UUID> getMembers() {
        return List.copyOf(members);
    }

    public boolean addMembers(UUID playerId) {
        if (members.contains(playerId)) {
            return false;
        }

        members.add(playerId);
        return true;
    }

    public boolean hasJoinRequest(UUID playerId) {
        return joinRequests.stream()
            .anyMatch(request -> request.playerId().equals(playerId));
    }

    public boolean addJoinRequest(UUID playerId, String playerName, long expiresAt) {
        if (members.contains(playerId) || hasJoinRequest(playerId)) {
        return false;
        }

        joinRequests.add(new JoinRequest(playerId, playerName, expiresAt));
        return true;
    }

    public boolean removeJoinRequest(UUID playerId) {
        return joinRequests.removeIf(request -> request.playerId().equals(playerId));
    }

    public boolean removeExpiredJoinRequests(long now) {
        return joinRequests.removeIf(request -> request.expiresAt() <= now);
    }

    public static final Codec<Team> CODEC = RecordCodecBuilder.create(instance ->
        instance.group(
        Codec.STRING.fieldOf("name").forGetter(Team::getName),
        UUIDUtil.CODEC.fieldOf("owner").forGetter(Team::getOwner),
        UUIDUtil.CODEC.listOf().fieldOf("members").forGetter(Team::getMembers),
        Codec.STRING.optionalFieldOf("color", "white").forGetter(Team::getColor),
        UUIDUtil.CODEC.listOf().optionalFieldOf("teamAdmins", List.of()).forGetter(Team::getTeamAdmins),
        JOIN_REQUEST_CODEC.listOf().optionalFieldOf("joinRequests", List.of()).forGetter(Team::getJoinRequests),
        Codec.unboundedMap(Codec.STRING, Codec.STRING).optionalFieldOf("memberNames", Map.of()).forGetter(Team::getMemberNames)
        ).apply(instance, Team::new)
    );

    private Team(String name, UUID owner, List<UUID> members, String color, List<UUID> teamAdmins, List<JoinRequest> joinRequests, Map<String, String> memberNames) {
        this.name = name;
        this.owner = owner;
        this.members.addAll(members);
        this.color = color;
        this.teamAdmins.addAll(teamAdmins);
        this.joinRequests.addAll(joinRequests);
        this.memberNames.putAll(memberNames);
    }

    public boolean removeMember(UUID playerId) {
        if (!members.remove(playerId)) {
            return false;
        }

        if (owner.equals(playerId) && !members.isEmpty()) {
            owner = members.get(0);
        }

        memberNames.remove(playerId.toString());
        teamAdmins.remove(playerId);

        return true;
    }

    private String color;

    public String getColor() {
        return color;
    }

    public List<UUID> getTeamAdmins() {
        return List.copyOf(teamAdmins);
    }

    public void setName(String name) {
        this.name = name;
    }

    public void setColor(String color) {
        this.color = color;
    }

    public List<JoinRequest> getJoinRequests() {
        return List.copyOf(joinRequests);
    }

    public Map<String, String> getMemberNames() {
        return Map.copyOf(memberNames);
    }

    public void setMemberName(UUID playerId, String playerName) {
        memberNames.put(playerId.toString(), playerName);
    }

    public String getMemberName(UUID playerId) {
        return memberNames.getOrDefault(playerId.toString(), playerId.toString());
    }

    public boolean isTeamAdmin(UUID playerId) {
        return teamAdmins.contains(playerId);
    }

    public boolean kickMember(UUID playerId) {
        if (!members.remove(playerId)) {
            return false;
        }

        teamAdmins.remove(playerId);

        if (owner.equals(playerId) && !members.isEmpty()) {
            owner = members.get(0);
        }

        memberNames.remove(playerId.toString());
        return true;
    }
}