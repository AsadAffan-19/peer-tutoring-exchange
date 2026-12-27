package edu.sst.peertutoringexchange;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@Transactional
class ExchangeIT {
    private MockMvc api;
    private final String email = "asha" + System.nanoTime() + "@example.test";
    private final String profile = """
            {"name":"Asha Rao","email":"%s","bio":"Teaches Java to beginners","tags":["Java","java"]}
            """.formatted(email);

    @BeforeEach
    void setup(@Autowired WebApplicationContext context) {
        api = MockMvcBuilders.webAppContextSetup(context).build();
    }

    private long addTutor() throws Exception {
        String json = api.perform(post("/api/profiles").contentType("application/json").content(profile))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.tags.length()").value(1))
                .andReturn().getResponse().getContentAsString();
        return tools.jackson.databind.json.JsonMapper.shared().readTree(json).get("id").asLong();
    }

    @Test
    void profileWalkthrough() throws Exception {
        long id = addTutor();
        String url = "/api/profiles/" + id;
        api.perform(get("/api/profiles")).andExpect(status().isOk()).andExpect(jsonPath("$").isArray());
        api.perform(get(url)).andExpect(status().isOk()).andExpect(jsonPath("$.email").value(email));
        api.perform(get("/api/profiles/search?tag=JaVA")).andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == " + id + ")]").isNotEmpty());
        api.perform(put(url).contentType("application/json").content(profile.replace("Asha Rao", "Asha R.")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.id").value(id));
        api.perform(patch(url).contentType("application/json").content("""
                {"bio":"Teaches Java and SQL","name":null}
                """)).andExpect(status().isOk()).andExpect(jsonPath("$.bio").value("Teaches Java and SQL"))
                .andExpect(jsonPath("$.name").value("Asha R.")).andExpect(jsonPath("$.email").value(email))
                .andExpect(jsonPath("$.tags[0]").value("java"));
        api.perform(post("/api/profiles").contentType("application/json")
                .content(profile.replace(email, email.toUpperCase()))).andExpect(status().isConflict());
    }

    @Test
    void offerWalkthrough() throws Exception {
        long owner = addTutor();
        String byOwner = "/api/listings/by-owner/" + owner;
        api.perform(get(byOwner)).andExpect(status().isOk()).andExpect(content().json("[]"));
        String offer = """
                {"ownerId":%d,"title":"Java collections practice",
                 "description":"Beginner exercises on lists and maps","tags":["collections"]}
                """.formatted(owner);
        String json = api.perform(post("/api/listings").contentType("application/json").content(offer))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.owner").doesNotExist())
                .andReturn().getResponse().getContentAsString();
        long id = tools.jackson.databind.json.JsonMapper.shared().readTree(json).get("id").asLong();
        String url = "/api/listings/" + id;
        api.perform(get("/api/listings")).andExpect(status().isOk()).andExpect(jsonPath("$").isArray());
        api.perform(get(url)).andExpect(status().isOk()).andExpect(jsonPath("$.ownerId").value(owner));
        api.perform(get(byOwner)).andExpect(status().isOk()).andExpect(jsonPath("$[0].id").value(id));
        api.perform(get("/api/listings/search?tag=CoLLections")).andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == " + id + ")]").isNotEmpty());
        api.perform(put(url).contentType("application/json").content(offer.replace("Beginner", "Intermediate")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.id").value(id));
        api.perform(patch(url).contentType("application/json").content("""
                {"title":"Lists and maps"}
                """)).andExpect(status().isOk()).andExpect(jsonPath("$.ownerId").value(owner))
                .andExpect(jsonPath("$.description").value("Intermediate exercises on lists and maps"))
                .andExpect(jsonPath("$.tags[0]").value("collections"));
        api.perform(get(url)).andExpect(jsonPath("$.title").value("Lists and maps"));
    }

    @Test
    void invalidRequests() throws Exception {
        for (String url : new String[]{"/api/profiles", "/api/listings"}) {
            api.perform(get(url + "/search?tag=missing" + System.nanoTime()))
                    .andExpect(status().isOk()).andExpect(content().json("[]"));
            api.perform(get(url + "/search?tag= ")).andExpect(status().isBadRequest());
            api.perform(get(url + "/999999999999")).andExpect(status().isNotFound());
            api.perform(post(url).contentType("application/json").content("{}")).andExpect(status().isBadRequest());
            api.perform(put(url + "/1").contentType("application/json").content("{}")).andExpect(status().isBadRequest());
            api.perform(patch(url + "/1").contentType("application/json").content("{\"tags\":[\"\"]}"))
                    .andExpect(status().isBadRequest());
        }
        api.perform(get("/api/listings/by-owner/999999999999")).andExpect(status().isNotFound());
        api.perform(post("/api/listings").contentType("application/json").content("""
                {"ownerId":999999999999,"title":"SQL","description":"Beginner joins","tags":["sql"]}
                """)).andExpect(status().isNotFound());
    }
}
