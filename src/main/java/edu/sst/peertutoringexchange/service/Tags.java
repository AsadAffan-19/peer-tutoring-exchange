package edu.sst.peertutoringexchange.service;

import org.springframework.web.server.ResponseStatusException;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;
import static org.springframework.http.HttpStatus.BAD_REQUEST;

class Tags {
    static String clean(String tag) {
        String value = tag.strip().toLowerCase(Locale.ROOT);
        if (value.isBlank() || value.length() > 40 || value.contains(",")) {
            throw new ResponseStatusException(BAD_REQUEST, "Enter one tag at a time");
        }
        return value;
    }

    static Set<String> cleanAll(Set<String> tags) {
        Set<String> result = new LinkedHashSet<>();
        for (String tag : tags) {
            result.add(clean(tag));
        }
        return result;
    }
}
