package com.campaignorbit.org;

import com.campaignorbit.audit.AuditLog;
import com.campaignorbit.campaign.Channel;
import com.campaignorbit.campaign.ChannelRepository;
import com.campaignorbit.common.ApiException;
import com.campaignorbit.identity.Actor;
import com.campaignorbit.identity.AppUser;
import com.campaignorbit.identity.AppUserRepository;
import com.campaignorbit.identity.Role;
import com.campaignorbit.identity.SessionService;
import com.campaignorbit.identity.Team;
import com.campaignorbit.identity.TeamRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class DirectoryService {
    private final CompanyRepository companies;
    private final AppUserRepository users;
    private final TeamRepository teams;
    private final ChannelRepository channels;
    private final SessionService sessions;
    private final PasswordEncoder passwords;
    private final AuditLog audit;

    public DirectoryService(
            CompanyRepository companies,
            AppUserRepository users,
            TeamRepository teams,
            ChannelRepository channels,
            SessionService sessions,
            PasswordEncoder passwords,
            AuditLog audit) {
        this.companies = companies;
        this.users = users;
        this.teams = teams;
        this.channels = channels;
        this.sessions = sessions;
        this.passwords = passwords;
        this.audit = audit;
    }

    public Company company() {
        return companies.findAll().stream().findFirst().orElseThrow(() -> ApiException.notFound());
    }

    @Transactional
    public Company updateCompany(Actor actor, String name, String timeZone, String currency, Boolean approval, String heading) {
        requireAdmin(actor);
        Company company = company();
        if (name != null && !name.isBlank()) company.setName(name.trim());
        if (timeZone != null && !timeZone.isBlank()) company.setTimeZone(timeZone.trim());
        if (currency != null && currency.trim().length() == 3) company.setCurrencyCode(currency.trim().toUpperCase());
        if (approval != null) company.setCampaignsRequireApproval(approval);
        if (heading != null) company.setDefaultFormHeading(heading);
        return company;
    }

    @Transactional
    public void setLogo(Actor actor, String path) {
        requireAdmin(actor);
        company().setLogoPath(path);
    }

    @Transactional
    public AppUser createUser(Actor actor, String name, String email, Role role, UUID teamId, String territory, String password) {
        requireAdmin(actor);
        String normalised = SessionService.normalize(email);
        if (users.findByEmailIgnoreCase(normalised).isPresent()) {
            throw ApiException.conflict("That email is already a user.");
        }
        if (teamId != null && !teams.existsById(teamId)) throw ApiException.validation("Unknown team.");
        AppUser user = new AppUser();
        user.setName(name.trim());
        user.setEmail(normalised);
        user.setRole(role);
        user.setTeamId(teamId);
        user.setTerritoryLabel(territory);
        user.setStatus("ACTIVE");
        if (password != null && !password.isBlank()) {
            user.setPasswordHash(passwords.encode(password));
            user.setMustChangePassword(true);
        }
        users.save(user);
        audit.record(actor.id(), "USER_CREATED", "USER", user.getId(), Map.of("role", role.name()));
        return user;
    }

    @Transactional
    public AppUser patchUser(Actor actor, UUID id, String name, Role role, UUID teamId, String territory, String status) {
        requireAdmin(actor);
        AppUser user = users.findById(id).orElseThrow(ApiException::notFound);
        Role previous = user.getRole();
        if (name != null) user.setName(name);
        if (role != null) user.setRole(role);
        if (teamId != null) user.setTeamId(teamId);
        if (territory != null) user.setTerritoryLabel(territory);
        if (status != null) user.setStatus(status);
        if (role != null && role != previous) {
            audit.record(actor.id(), "ROLE_CHANGED", "USER", user.getId(), Map.of("from", previous.name(), "to", role.name()));
        }
        if ("DISABLED".equals(status)) {
            sessions.revokeUser(user.getId());
            audit.record(actor.id(), "USER_DISABLED", "USER", user.getId(), Map.of());
        }
        return user;
    }

    public List<Team> teams() { return teams.findAll(); }

    @Transactional
    public Team createTeam(Actor actor, String name) {
        requireAdmin(actor);
        if (teams.existsByNameIgnoreCase(name.trim())) throw ApiException.conflict("That team name is already used.");
        Team team = new Team();
        team.setName(name.trim());
        return teams.save(team);
    }

    @Transactional
    public Team renameTeam(Actor actor, UUID id, String name) {
        requireAdmin(actor);
        Team team = teams.findById(id).orElseThrow(ApiException::notFound);
        team.setName(name.trim());
        return team;
    }

    @Transactional
    public void deleteTeam(Actor actor, UUID id) {
        requireAdmin(actor);
        if (users.countByTeamId(id) > 0) throw ApiException.conflict("Move users off the team before deleting it.");
        teams.deleteById(id);
    }

    public List<Channel> channels(boolean includeRetired) {
        return includeRetired ? channels.findAll() : channels.findByRetiredFalseOrderByName();
    }

    @Transactional
    public Channel addChannel(Actor actor, String name) {
        requireAdmin(actor);
        if (channels.existsByNameIgnoreCase(name.trim())) throw ApiException.conflict("That channel already exists.");
        Channel channel = new Channel();
        channel.setName(name.trim());
        channel.setRetired(false);
        return channels.save(channel);
    }

    @Transactional
    public Channel patchChannel(Actor actor, UUID id, String name, Boolean retired) {
        requireAdmin(actor);
        Channel channel = channels.findById(id).orElseThrow(ApiException::notFound);
        if (name != null && !name.isBlank()) channel.setName(name.trim());
        if (retired != null) channel.setRetired(retired);
        return channel;
    }

    private static void requireAdmin(Actor actor) {
        if (!actor.isAdmin()) throw ApiException.forbidden("Only an administrator can do that.");
    }
}
