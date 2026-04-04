package com.skylab.skyl_app.business.concretes;

import com.skylab.skyl_app.business.abstracts.UrlService;
import com.skylab.skyl_app.core.exceptions.AliasAlreadyExistsException;
import com.skylab.skyl_app.core.exceptions.UrlNotFoundException;
import com.skylab.skyl_app.dataAccess.UrlDao;
import com.skylab.skyl_app.entities.Url;
import com.skylab.skyl_app.entities.dtos.UrlShortenDto;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class UrlManager implements UrlService {

    private final UrlDao urlDao;

    public UrlManager(UrlDao urlDao) {
        this.urlDao = urlDao;
    }

    @Override
    public Url redirect(String alias) {
        Optional<Url> url = urlDao.findByAlias(alias);

        if (url.isEmpty()) {
            throw new UrlNotFoundException("Url not found");
        }

        url.get().setClickCount(url.get().getClickCount() + 1);
        return urlDao.save(url.get());
    }

    @Override
    public void deleteUrl(int urlId) {
        UUID currentUserUuid = getCurrentUserUuid();

        var urlResult = urlDao.findById(urlId);
        if (urlResult.isEmpty()) {
            throw new UrlNotFoundException("Url not found");
        }

        var url = urlResult.get();

        boolean isModerator = hasAuthority("skylapp:moderator");
        boolean isOwner = url.getCreatedByUserId() != null && url.getCreatedByUserId().equals(currentUserUuid);

        if (!isModerator && !isOwner) {
            throw new UrlNotFoundException("You are not authorized to delete this url");
        }

        urlDao.delete(url);
    }

    @Override
    public Url shorten(UrlShortenDto urlShortenDto) {
        UUID currentUserUuid = getCurrentUserUuid();

        if (checkIfAliasExists(urlShortenDto.getAlias())) {
            throw new AliasAlreadyExistsException("Alias already exists");
        }

        if (urlShortenDto.getAlias() == null || urlShortenDto.getAlias().isEmpty()) {
            urlShortenDto.setAlias(generateRandomAlias());
        }

        if (checkIfUrlHasProtocol(urlShortenDto.getUrl())) {
            urlShortenDto.setUrl("https://" + urlShortenDto.getUrl());
        }

        Url url = new Url();
        url.setAlias(urlShortenDto.getAlias());
        url.setUrl(urlShortenDto.getUrl());
        url.setClickCount(0);

        url.setCreatedByUserId(currentUserUuid);

        return urlDao.save(url);
    }

    @Override
    public List<Url> getAllUrls() {
        var urls = urlDao.findAll();

        if (urls.isEmpty()) {
            throw new UrlNotFoundException("No urls found");
        }

        return urls;
    }

    @Override
    public Url updateUrl(int urlId, UrlShortenDto urlShortenDto) {
        UUID currentUserUuid = getCurrentUserUuid();

        var urlResult = urlDao.findById(urlId);
        if (urlResult.isEmpty()) {
            throw new UrlNotFoundException("Url not found");
        }

        var url = urlResult.get();

        boolean isModerator = hasAuthority("skylapp:moderator");
        boolean isOwner = url.getCreatedByUserId() != null && url.getCreatedByUserId().equals(currentUserUuid);

        if (!isModerator && !isOwner) {
            throw new UrlNotFoundException("You are not authorized to update this url");
        }

        if (checkIfAliasExistsExceptCurrent(urlShortenDto.getAlias(), urlId)) {
            throw new AliasAlreadyExistsException("Alias already exists");
        }

        url.setAlias(urlShortenDto.getAlias().isEmpty() ? url.getAlias() : urlShortenDto.getAlias());
        url.setUrl(urlShortenDto.getUrl().isEmpty() ? url.getUrl() : urlShortenDto.getUrl());

        return urlDao.save(url);
    }

    @Override
    public List<Url> getUserUrls() {
        UUID currentUserUuid = getCurrentUserUuid();

        var urls = urlDao.findAllByCreatedByUserId(currentUserUuid);

        if (urls.isEmpty()) {
            throw new UrlNotFoundException("No urls found");
        }

        return urls;
    }

    @Override
    public Url shortenAsAdmin(UrlShortenDto urlShortenDto) {
        if (checkIfAliasExists(urlShortenDto.getAlias())) {
            throw new AliasAlreadyExistsException("Alias already exists");
        }

        if (urlShortenDto.getAlias() == null || urlShortenDto.getAlias().isEmpty()) {
            urlShortenDto.setAlias(generateRandomAlias());
        }

        if (checkIfUrlHasProtocol(urlShortenDto.getUrl())) {
            urlShortenDto.setUrl("https://" + urlShortenDto.getUrl());
        }

        Url url = new Url();
        url.setAlias(urlShortenDto.getAlias());
        url.setUrl(urlShortenDto.getUrl());
        url.setClickCount(0);

        return urlDao.save(url);
    }


    private boolean checkIfUrlHasProtocol(String url) {
        return !url.startsWith("http://") && !url.startsWith("https://");
    }

    private String generateRandomAlias() {
        String characters = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789";
        StringBuilder alias = new StringBuilder();

        for (int i = 0; i < 8; i++) {
            int index = (int) (characters.length() * Math.random());
            alias.append(characters.charAt(index));
        }

        if (checkIfAliasExists(alias.toString())) {
            return generateRandomAlias();
        }

        return alias.toString();
    }

    private boolean checkIfAliasExists(String alias) {
        return urlDao.findByAlias(alias).isPresent();
    }

    private boolean checkIfAliasExistsExceptCurrent(String alias, int urlId) {
        var url = urlDao.findByAlias(alias);
        return url.isPresent() && url.get().getId() != urlId;
    }

    private boolean hasAuthority(String authority) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null) {
            return false;
        }
        return authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals(authority));
    }

    private UUID getCurrentUserUuid() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof Jwt jwt) {
            return UUID.fromString(jwt.getClaimAsString("sub"));
        }
        throw new RuntimeException("Unauthorized: Valid Keycloak token not found in context");
    }
}