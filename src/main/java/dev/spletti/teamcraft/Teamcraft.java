package dev.spletti.teamcraft;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

import com.mojang.brigadier.arguments.StringArgumentType;

import net.fabricmc.fabric.api.message.v1.ServerMessageEvents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.ChatType;
import net.minecraft.network.chat.FilterMask;
import net.minecraft.network.chat.OutgoingChatMessage;
import net.minecraft.network.chat.PlayerChatMessage;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.ArrayList;
import net.minecraft.ChatFormatting;
import net.minecraft.server.permissions.Permission;
import net.minecraft.server.permissions.Permissions;

public class Teamcraft implements ModInitializer {
    @Override
    public void onInitialize() {
        System.out.println("Teamcaft loaded");

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, enviroment) -> {
            dispatcher.register(Commands.literal("teamcraft")
                .executes(context -> {
                    context.getSource().sendSuccess(
                        () -> Component.literal("Teamcraft loaded"),
                        false
                    );
                    return 1;   
                })
                .then(Commands.literal("help")
                    .executes(context -> {
                        context.getSource().sendSuccess(
                            () -> Component.literal("/teamcraft help -> shows all commands"),
                            false
                        );
                        return 1;
                    })
                )
                .then(Commands.literal("create")
                    .then(Commands.argument("name", StringArgumentType.word())
                        .executes(context -> {
                            String name = StringArgumentType.getString(context, "name");
                            var player = context.getSource().getPlayerOrException();
                            Team team = new Team(name, player.getUUID());
                            TeamData teamData = TeamData.get(context.getSource().getServer());

                            if (teamData.hasTeamName(name)) {
                                context.getSource().sendFailure(
                                    Component.literal("A team with that name already exists.")
                                );
                                return 0;
                            }

                            if (!teamData.addTeam(team)) {
                                context.getSource().sendFailure(
                                    Component.literal("You are already in a Team.")
                                );
                                return 0;
                            }

                            context.getSource().sendSuccess(
                                () -> Component.literal("Team created: " + team.getName()),
                                false
                            );
                            return 1;
                        })
                    )
                )
                .then(Commands.literal("leave")
                    .executes(context -> {
                        var player = context.getSource().getPlayerOrException();
                        TeamData teamData = TeamData.get(context.getSource().getServer());

                        if (!teamData.leaveTeam(player.getUUID())) {
                            context.getSource().sendFailure(
                                Component.literal("You are not in a team.")
                            );
                            return 0;
                        }

                        context.getSource().sendSuccess(
                            () -> Component.literal("You left your team."),
                            false
                        );
                        return 1;
                    })
                )
                .then(Commands.literal("list")
                    .executes(context -> {
                        var teamNames = TeamData.get(context.getSource().getServer()).getTeamNames();

                        if (teamNames.isEmpty()) {
                            context.getSource().sendFailure(
                                Component.literal("There are no teams.")
                            );
                            return 0;
                        }
                        for (String teamName : teamNames) {
                            context.getSource().sendSuccess(
                                () -> Component.literal(String.join(", ", teamNames)),
                                false
                            );
                        }
                        return 1;
                    })
                )
                .then(Commands.literal("modify")
                    .then(Commands.argument("teamName", StringArgumentType.word())
                        .suggests((context, builder) -> {
                            // Admin Case - suggest all team names
                            if (context.getSource().permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER)) {
                                List<String> teamNames = TeamData
                                    .get(context.getSource().getServer())
                                    .getTeamNames();

                                String typedText = builder.getRemaining().toLowerCase(Locale.ROOT);

                                for (String teamName : teamNames) {
                                    if (teamName.toLowerCase(Locale.ROOT).startsWith(typedText)) {
                                        builder.suggest(teamName);
                                    }
                                }
                                return builder.buildFuture();
                            }
                            // Regular player Case - no suggestions
                            return builder.buildFuture();
                        })
                        .then(Commands.literal("name")
                            .then(Commands.argument("newName", StringArgumentType.word())
                                .executes(context -> {
                                    var player = context.getSource().getPlayerOrException();
                                    TeamData teamData = TeamData.get(context.getSource().getServer());
                                    var foundTeam = teamData.findTeam(player.getUUID());

                                    if (foundTeam.isEmpty()) {
                                        context.getSource().sendFailure(
                                            Component.literal("You are not in a Team.")
                                        );
                                        return 0;
                                    }

                                    Team team = foundTeam.get();

                                    if (!team.getOwner().equals(player.getUUID())) {
                                        context.getSource().sendFailure(
                                            Component.literal("Only the owner can change the team name.")
                                        );
                                        return 0;
                                    }

                                    String newName = StringArgumentType.getString(context, "newName");

                                    if(!teamData.renameTeam(team, newName)) {
                                        context.getSource().sendFailure(
                                            Component.literal("A team with that name already exists.")
                                        );
                                        return 0;
                                    }

                                    context.getSource().sendSuccess(
                                        () -> Component.literal("Team name changed to " + newName),
                                        false
                                    );
                                    return 1;
                                })
                            )
                        )
                        .then(Commands.literal("color")
                            .then(Commands.argument("color", StringArgumentType.word())
                                .executes(context -> {
                                    var player = context.getSource().getPlayerOrException();
                                    TeamData teamData = TeamData.get(context.getSource().getServer());
                                    var foundTeam = teamData.findTeam(player.getUUID());

                                    if (foundTeam.isEmpty()) {
                                        context.getSource().sendFailure(
                                            Component.literal("You are not in a team.")
                                        );
                                        return 0;
                                    }

                                    Team team = foundTeam.get();

                                    if (!team.getOwner().equals(player.getUUID())) {
                                        context.getSource().sendFailure(
                                            Component.literal("Only the owner can change the team color.")
                                        );
                                        return 0;
                                    }

                                    String color = StringArgumentType.getString(context, "color")
                                        .toLowerCase(Locale.ROOT);
                                    List<String> allowedColors = List.of(
                                        "black", "dark_blue", "dark_green", "dark_aqua",
                                        "dark_red", "dark_purple", "gold", "gray",
                                        "dark_gray", "blue", "green", "aqua",
                                        "red", "light_purple", "yellow", "white"
                                    );

                                    if (!allowedColors.contains(color)) {
                                        context.getSource().sendFailure(
                                            Component.literal("Invalid color. Use a standard Minecraft color name.")
                                        );
                                        return 0;
                                    }

                                    teamData.setTeamColor(team, color);
                                    context.getSource().sendSuccess(
                                        () -> Component.literal("Team color changed to " + color + "."),
                                        false
                                    );
                                    return 1;
                                })
                            )
                        )
                    )
                )
                .then(Commands.literal("join")
                    .then(Commands.argument("teamName", StringArgumentType.word())
                        .suggests((context, builder) -> {
                            List<String> teamNames = TeamData
                                .get(context.getSource().getServer())
                                .getTeamNames();
                                
                            String typedText = builder.getRemaining().toLowerCase(Locale.ROOT);

                            for (String teamName : teamNames) {
                                if (teamName.toLowerCase(Locale.ROOT).startsWith(typedText)) {
                                    builder.suggest(teamName);
                                }
                            }

                            return builder.buildFuture();
                        })
                        .executes(context -> {
                            var player = context.getSource().getPlayerOrException();
                            TeamData teamData = TeamData.get(context.getSource().getServer());
                            String teamName = StringArgumentType.getString(context, "teamName");
                            var foundTeam = teamData.findTeamByName(teamName);

                            if (foundTeam.isEmpty()) {
                                context.getSource().sendFailure(
                                    Component.literal("That team doesn't exist.")
                                );
                                return 0;
                            }

                            Team team = foundTeam.get();

                            if (context.getSource().permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER)) {
                                if (!teamData.addMemberToJoin(player.getUUID(), team)) {
                                    context.getSource().sendFailure(
                                        Component.literal("You may already be in a team.")
                                    );
                                    return 0;
                                }

                                context.getSource().sendSuccess(
                                    () -> Component.literal("You joined " + team.getName() + "."),
                                    false
                                );
                                return 1;
                            }
                            
                            if (!teamData.requestToJoin(player.getUUID(), player.getName().getString() ,team)) {
                                context.getSource().sendFailure(
                                    Component.literal("You may already be in a team or have already requested to join.")
                                );
                                return 0;
                            }

                            var server = context.getSource().getServer();
                            String requesterName = player.getName().getString();
                            for (var memberId : team.getMembers()) {
                                ServerPlayer member = server.getPlayerList().getPlayer(memberId);
                                if (member != null) {
                                    member.sendSystemMessage(
                                        Component.literal(requesterName + " wants to join your team. Use /teamcraft approve " + requesterName)
                                    );
                                }
                            }


                            context.getSource().sendSuccess(
                                () -> Component.literal("Join request send to " + team.getName() + "."),
                                false
                            );
                            return 1;
                        })
                    )
                )
                .then(Commands.literal("requests")
                    .executes(context -> {
                        var player = context.getSource().getPlayerOrException();
                        TeamData teamData = TeamData.get(context.getSource().getServer());
                        var foundTeam = teamData.findTeam(player.getUUID());

                        if (foundTeam.isEmpty()) {
                            context.getSource().sendFailure(
                                Component.literal("You are not in a Team")
                            );
                            return 0;
                        }

                        var requests = teamData.getActivRequests(foundTeam.get());
                        if (requests.isEmpty()) {
                            context.getSource().sendSuccess(
                                () -> Component.literal("There are no pending join requests"),
                                false
                            );
                            return 1;
                        }

                        List<String> names = new ArrayList<>();
                        for (Team.JoinRequest request : requests) {
                            String name = request.playerName().isEmpty()
                                ? request.playerId().toString()
                                : request.playerName();
                            names.add(name);
                        }

                        context.getSource().sendSuccess(
                            () -> Component.literal("Pendinf join requests: " + String.join(", ", names)),
                            false
                        );
                        return 1;
                    })
                )
                .then(Commands.literal("approve")
                    .then(Commands.argument("playerName", StringArgumentType.word())
                        .suggests((context, builder) -> {
                            var player = context.getSource().getPlayer();
                            if (player == null) {
                                return builder.buildFuture();
                            }

                            if (context.getSource().permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER)) {
                                for (ServerPlayer p : context.getSource().getServer().getPlayerList().getPlayers()) {
                                    if (p.getName().getString().toLowerCase(Locale.ROOT).startsWith(builder.getRemaining().toLowerCase(Locale.ROOT))) {
                                        builder.suggest(p.getName().getString());
                                    }
                                }
                                return builder.buildFuture();
                            }

                            TeamData teamData = TeamData.get(context.getSource().getServer());
                            var foundTeam = teamData.findTeam(player.getUUID());
                            if (foundTeam.isEmpty()) {
                                return builder.buildFuture();
                            }

                            String typedText = builder.getRemaining().toLowerCase(Locale.ROOT);
                            for (Team.JoinRequest request : teamData.getActivRequests(foundTeam.get())) {
                                if (!request.playerName().isEmpty()
                                    && request.playerName().toLowerCase(Locale.ROOT).startsWith(typedText)) {
                                    builder.suggest(request.playerName());
                                }
                            }
                            return builder.buildFuture();
                        })
                        .executes(context -> {
                            var player = context.getSource().getPlayerOrException();
                            TeamData teamData = TeamData.get(context.getSource().getServer());
                            var foundTeam = teamData.findTeam(player.getUUID());

                            if (foundTeam.isEmpty()) {
                                context.getSource().sendFailure(
                                    Component.literal("You are not in a team.")
                                );
                                return 0;
                            }

                            String playerName = StringArgumentType.getString(context, "playerName");
                            Team.JoinRequest matchingRequest = null;
                            for (Team.JoinRequest request : teamData.getActivRequests(foundTeam.get())) {
                                if (request.playerName().equalsIgnoreCase(playerName)) {
                                    matchingRequest = request;
                                    break;
                                }
                            }

                            if (matchingRequest == null) {
                                context.getSource().sendFailure(
                                    Component.literal("No pending join request from " + playerName + ".")
                                );
                                return 0;
                            }

                            if (!teamData.approveJoinRequest(player.getUUID(), matchingRequest.playerId())) {
                                context.getSource().sendFailure(
                                    Component.literal("Could not approve join request.")
                                );
                                return 0;
                            }

                            String approvedName = matchingRequest.playerName();
                            context.getSource().sendSuccess(
                                () -> Component.literal("Approved " + approvedName + "to join your team."),
                                false
                            );
                            return 1;
                        })
                    )
                )
                .then(Commands.literal("delete")
                    .then(Commands.argument("teamName", StringArgumentType.word())
                        .suggests((context, builder) -> {
                            if (context.getSource().permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER)) {
                                List<String> teamNames = TeamData
                                    .get(context.getSource().getServer())
                                    .getTeamNames();

                                String typedText = builder.getRemaining().toLowerCase(Locale.ROOT);

                                for (String teamName : teamNames) {
                                    if (teamName.toLowerCase(Locale.ROOT).startsWith(typedText)) {
                                        builder.suggest(teamName);
                                    }
                                }
                                return builder.buildFuture();
                            }
                            return builder.buildFuture();
                        })
                        .executes(context -> {
                            var player = context.getSource().getPlayerOrException();
                            TeamData teamData = TeamData.get(context.getSource().getServer());
                            var foundTeam = teamData.findTeam(player.getUUID());

                            if (foundTeam.isEmpty()) {
                                context.getSource().sendFailure(
                                    Component.literal("You are not in a team.")
                                );
                                return 0;
                            }
                            
                            Team team = foundTeam.get();

                            if (!team.getOwner().equals(player.getUUID()) && !context.getSource().permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER)) {
                                context.getSource().sendFailure(
                                    Component.literal("Only the owner or a server administrator can delete the team.")
                                );
                                return 0;
                            }

                            if (!teamData.deleteTeam(team)) {
                                context.getSource().sendFailure(
                                    Component.literal("Could not delete the team.")
                                );
                                return 0;
                            }

                            context.getSource().sendSuccess(
                                () -> Component.literal("Team deleted: " + team.getName()),
                                false
                            );
                            return 1;
                        })
                    )
                )
                .then(Commands.literal("kick")
                    .then(Commands.argument("playerName", StringArgumentType.word())
                        .suggests((context, builder) -> {
                            var player = context.getSource().getPlayer();
                            if (player == null) {
                                return builder.buildFuture();
                            }

                            TeamData teamData = TeamData.get(context.getSource().getServer());
                            var foundTeam = teamData.findTeam(player.getUUID());
                            if (foundTeam.isEmpty()) {
                                return builder.buildFuture();
                            }

                            if (context.getSource().permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER)) {
                                for (ServerPlayer p : context.getSource().getServer().getPlayerList().getPlayers()) {
                                    if (p.getName().getString().toLowerCase(Locale.ROOT).startsWith(builder.getRemaining().toLowerCase(Locale.ROOT))) {
                                        builder.suggest(p.getName().getString());
                                    }
                                }
                                return builder.buildFuture();
                            }

                            String typedText = builder.getRemaining().toLowerCase(Locale.ROOT);
                            for (UUID memberId : foundTeam.get().getMembers()) {
                                ServerPlayer p = context.getSource().getServer().getPlayerList().getPlayer(memberId);
                                if (p != null && p.getName().getString().toLowerCase(Locale.ROOT).startsWith(typedText)) {
                                    builder.suggest(p.getName().getString());
                                }
                            }
                            return builder.buildFuture();
                        })
                        .executes(context -> {
                            var player = context.getSource().getPlayerOrException();
                            TeamData teamData = TeamData.get(context.getSource().getServer());
                            var foundTeam = teamData.findTeam(player.getUUID());

                            if (foundTeam.isEmpty()) {
                                context.getSource().sendFailure(
                                    Component.literal("You are not in a team.")
                                );
                                return 0;
                            }

                            Team team = foundTeam.get();

                            if (!team.getOwner().equals(player.getUUID()) && !team.isTeamAdmin(player.getUUID())) {
                                context.getSource().sendFailure(
                                    Component.literal("Only the owner or team admins can kick members.")
                                );
                                return 0;
                            }

                            String playerName = StringArgumentType.getString(context, "playerName");

                            ServerPlayer targetPlayer = null;
                            for (ServerPlayer p : context.getSource().getServer().getPlayerList().getPlayers()) {
                                if (p.getName().getString().equalsIgnoreCase(playerName)) {
                                    targetPlayer = p;
                                    break;
                                }
                            }
                            if (targetPlayer == null) {
                                context.getSource().sendFailure(
                                    Component.literal("Player not found.")
                                );
                                return 0;
                            }

                            context.getSource().sendSuccess(
                                () -> Component.literal("Kicked " + playerName + " from the team."),
                                false
                            );
                            return 1;
                        })
                    )
                )
                .then(Commands.literal("info")
                    .then(Commands.argument("teamName", StringArgumentType.word())
                        .suggests((context, builder) -> {
                            if (context.getSource().permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER)) {
                                List<String> teamNames = TeamData
                                    .get(context.getSource().getServer())
                                    .getTeamNames();

                                String typedText = builder.getRemaining().toLowerCase(Locale.ROOT);

                                for (String teamName : teamNames) {
                                    if (teamName.toLowerCase(Locale.ROOT).startsWith(typedText)) {
                                        builder.suggest(teamName);
                                    }
                                }
                                return builder.buildFuture();
                            }
                            return builder.buildFuture();
                        })
                        .executes(context -> {
                            var player = context.getSource().getPlayerOrException();
                            TeamData teamData = TeamData.get(context.getSource().getServer());
                            
                            boolean isAdmin = context.getSource().permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER);
                            
                            String teamName = StringArgumentType.getString(context, "teamName");
                            var foundTeam = teamData.findTeamByName(teamName);
                            
                            if (foundTeam.isEmpty()) {
                                context.getSource().sendFailure(
                                    Component.literal("Team not found.")
                                );
                                return 0;
                            }
                            
                            Team team = foundTeam.get();
                            
                            context.getSource().sendSuccess(
                                () -> Component.literal("Team: " + team.getName()),
                                false
                            );
                            
                            context.getSource().sendSuccess(
                                () -> Component.literal("Color: " + team.getColor()),
                                false
                            );
                            
                            String ownerName = team.getMemberName(team.getOwner());
                            context.getSource().sendSuccess(
                                () -> Component.literal("Owner: " + ownerName),
                                false
                            );
                            
                            List<String> adminNames = new ArrayList<>();
                            for (UUID adminId : team.getTeamAdmins()) {
                                adminNames.add(team.getMemberName(adminId));
                            }
                            if (adminNames.isEmpty()) {
                                context.getSource().sendSuccess(
                                    () -> Component.literal("Team Admins: None"),
                                    false
                                );
                            } else {
                                context.getSource().sendSuccess(
                                    () -> Component.literal("Team Admins: " + String.join(", ", adminNames)),
                                    false
                                );
                            }
                            
                            List<String> memberNames = new ArrayList<>();
                            for (UUID memberId : team.getMembers()) {
                                memberNames.add(team.getMemberName(memberId));
                            }
                            context.getSource().sendSuccess(
                                () -> Component.literal("Members: " + String.join(", ", memberNames)),
                                false
                            );
                            
                            return 1;
                        }))
                    .executes(context -> {
                        var player = context.getSource().getPlayerOrException();
                        TeamData teamData = TeamData.get(context.getSource().getServer());
                        var foundTeam = teamData.findTeam(player.getUUID());

                        if (foundTeam.isEmpty()) {
                            context.getSource().sendFailure(
                                Component.literal("You are not in a team.")
                            );
                            return 0;
                        }

                        Team team = foundTeam.get();

                        context.getSource().sendSuccess(
                            () -> Component.literal("Team: " + team.getName()),
                            false
                        );
                        
                        context.getSource().sendSuccess(
                            () -> Component.literal("Color: " + team.getColor()),
                            false
                        );

                        String ownerName = team.getMemberName(team.getOwner());
                        context.getSource().sendSuccess(
                            () -> Component.literal("Owner: " + ownerName),
                            false
                        );

                        List<String> adminNames = new ArrayList<>();
                        for (UUID adminId : team.getTeamAdmins()) {
                            adminNames.add(team.getMemberName(adminId));
                        }
                        if (adminNames.isEmpty()) {
                            context.getSource().sendSuccess(
                                () -> Component.literal("Team Admins: None"),
                                false
                            );
                        } else {
                            context.getSource().sendSuccess(
                                () -> Component.literal("Team Admins: " + String.join(", ", adminNames)),
                                false
                            );
                        }

                        List<String> memberNames = new ArrayList<>();
                        for (UUID memberId : team.getMembers()) {
                            memberNames.add(team.getMemberName(memberId));
                        }
                        context.getSource().sendSuccess(
                            () -> Component.literal("Members: " + String.join(", ", memberNames)),
                            false
                        );

                        return 1;
                    })
                )
            );
        });

        ServerMessageEvents.ALLOW_CHAT_MESSAGE.register((message, sender, originalChatType) -> {
            var foundTeam = TeamData.get(sender.level().getServer())
                .findTeam(sender.getUUID());

            if (foundTeam.isEmpty()) {
                return true;
            }

            Team team = foundTeam.get();

            var teamPrefix = Component.literal("[" + team.getName() + "] ")
                .withStyle(ChatFormatting.valueOf(team.getColor().toUpperCase(Locale.ROOT)));
            var formatted = Component.empty()
            .append(teamPrefix)
                .append(sender.getName())
                .append(Component.literal(" "))
                .append(message.decoratedContent());

            PlayerChatMessage teamMessage = new PlayerChatMessage(
                message.link(),
                message.signature(),
                message.signedBody(),
                formatted,
                FilterMask.FULLY_FILTERED
            );

            ChatType.Bound teamChatType = ChatType.bind(
                TEAM_CHAT_TYPE,
                sender.level().registryAccess(),
                formatted
            );

            for (ServerPlayer recipient : sender.level().getServer().getPlayerList().getPlayers()) {
                recipient.sendChatMessage(
                    new OutgoingChatMessage.Player(teamMessage),
                    false,
                    teamChatType
                );
            }

            return false;
        });
    } 

    private static final ResourceKey<ChatType> TEAM_CHAT_TYPE =
        ResourceKey.create(
            Registries.CHAT_TYPE,
            Identifier.fromNamespaceAndPath("teamcraft", "team_chat")
        );
}