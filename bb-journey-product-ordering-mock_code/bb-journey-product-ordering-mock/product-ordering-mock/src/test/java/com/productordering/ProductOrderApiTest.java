package com.productordering;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "product-ordering.max-request-bytes=2048")
@AutoConfigureMockMvc
class ProductOrderApiTest {

    private static final String ORDER = """
            {"@type":"ProductOrder","category":"B2C","description":"old","externalId":[
              {"@type":"ExternalIdentifier","externalIdentifierType":"CSAId","id":"CSA-1"}],
             "productOrderItem":[
              {"@type":"ProductOrderItem","id":"100","action":"add","quantity":1,"custom":"kept",
               "billingAccount":{"@type":"BillingAccountRef","id":"1"}},
              {"@type":"ProductOrderItem","id":"120","action":"add","quantity":1,
               "billingAccount":{"@type":"BillingAccountRef","id":"2"}}]}""";

    @Autowired
    private MockMvc mvc;

    private final ObjectMapper json = new ObjectMapper();

    @Test
    void createsAndReadsAnOrder() throws Exception {
        String id = create();
        String body = body(mvc.perform(get("/productOrder/" + id)).andExpect(status().isOk()));
        assertEquals("acknowledged", at(body, "/state"));
        assertEquals("kept", at(body, "/productOrderItem/0/custom"));
        assertEquals("ProductOrder", at(body, "/@type"));
    }

    @Test
    void rejectsAnOrderWithoutItems() throws Exception {
        String body = body(mvc.perform(post("/productOrder").contentType("application/json")
                .content("{\"@type\":\"ProductOrder\"}")).andExpect(status().isBadRequest()));
        assertEquals("Error", at(body, "/@type"));
        assertEquals("400", at(body, "/code"));
    }

    @Test
    void listsWithFilterPagingAndFields() throws Exception {
        String listed = ORDER.replace("CSA-1", "CSA-LIST");
        mvc.perform(post("/productOrder").contentType("application/json").content(listed)).andExpect(status().isCreated());
        mvc.perform(post("/productOrder").contentType("application/json").content(listed)).andExpect(status().isCreated());
        String body = body(mvc.perform(get("/productOrder?limit=1&fields=category&CSAId=CSA-LIST&state=acknowledged,held"))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Result-Count", "1")));
        assertEquals("B2C", at(body, "/0/category"));
        assertTrue(json.readTree(body).at("/0/description").isMissingNode());
        mvc.perform(get("/productOrder?state=nonsense")).andExpect(status().isBadRequest());
        mvc.perform(get("/productOrder?limit=abc")).andExpect(status().isBadRequest());
    }

    @Test
    void patchesWithJsonAndMergePatch() throws Exception {
        for (String type : new String[]{"application/json", "application/merge-patch+json"}) {
            String body = body(patchOrder(create(), type, "{\"category\":\"B2B\",\"description\":null}")
                    .andExpect(status().isOk()));
            assertEquals("B2B", at(body, "/category"));
            assertTrue(json.readTree(body).at("/description").isMissingNode());
        }
    }

    @Test
    void patchesWithJsonPatch() throws Exception {
        String body = body(patchOrder(create(), "application/json-patch+json", """
                [{"op":"test","path":"/productOrderItem/0/quantity","value":1.0},
                 {"op":"replace","path":"/category","value":"B2B"},
                 {"op":"copy","from":"/category","path":"/description"},
                 {"op":"remove","path":"/productOrderItem/0"}]""").andExpect(status().isOk()));
        assertEquals("B2B", at(body, "/category"));
        assertEquals("B2B", at(body, "/description"));
        assertEquals("120", at(body, "/productOrderItem/0/id"));
    }

    @Test
    void failedJsonPatchChangesNothing() throws Exception {
        String id = create();
        patchOrder(id, "application/json-patch+json", """
                [{"op":"replace","path":"/category","value":"B2B"},
                 {"op":"test","path":"/priority","value":"9"}]""").andExpect(status().isBadRequest());
        patchOrder(id, "application/json-patch+json", """
                [{"op":"replace","path":"/category","value":"B2B"},
                 {"op":"test","path":"/description","value":"other"}]""").andExpect(status().isConflict());
        assertEquals("B2C", at(body(mvc.perform(get("/productOrder/" + id))), "/category"));
    }

    @Test
    void patchesWithJsonPatchQuery() throws Exception {
        String id = create();
        String body = body(patchOrder(id, "application/json-patch-query+json", """
                [{"op":"replace","path":"/productOrderItem/billingAccount/id?productOrderItem.id=120","value":"1889"}]""")
                .andExpect(status().isOk()));
        assertEquals("1", at(body, "/productOrderItem/0/billingAccount/id"));
        assertEquals("1889", at(body, "/productOrderItem/1/billingAccount/id"));

        body = body(patchOrder(id, "application/json-patch-query+json", """
                [{"op":"remove","path":"/productOrderItem?productOrderItem.billingAccount.id=1889"}]""")
                .andExpect(status().isOk()));
        assertEquals(1, json.readTree(body).at("/productOrderItem").size());

        // A filter that matches nothing, or is misspelt, must not change anything
        for (String filter : new String[]{"productOrderItem.id=999", "orderItem.id=100"}) {
            patchOrder(id, "application/json-patch-query+json",
                    "[{\"op\":\"replace\",\"path\":\"/productOrderItem/quantity?" + filter + "\",\"value\":5}]")
                    .andExpect(status().isBadRequest());
        }
    }

    @Test
    void patchesWithXml() throws Exception {
        String id = create();
        String xml = body(mvc.perform(patch("/productOrder/" + id)
                        .contentType("application/xml").accept("application/xml").content("""
                        <?xml version="1.0" encoding="UTF-8"?>
                        <ProductOrder type="ProductOrder" xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance">
                          <category>B2B &amp; more</category>
                          <description xsi:nil="true"/>
                          <note type="Note"><text>one note</text></note>
                        </ProductOrder>"""))
                .andExpect(status().isOk())
                .andExpect(content().contentType("application/xml"))
                .andExpect(content().string(containsString("<ProductOrder type=\"ProductOrder\""))));
        assertTrue(xml.contains("<category>B2B &amp; more</category>"));
        assertFalse(xml.contains("<description>"));

        // Lists and numbers keep their JSON types after an XML patch
        String body = body(mvc.perform(get("/productOrder/" + id)));
        assertEquals("one note", at(body, "/note/0/text"));
        assertTrue(json.readTree(body).at("/productOrderItem/0/quantity").isInt());
    }

    @Test
    void xmlPatchWithoutAcceptReturnsXml() throws Exception {
        String xml = body(mvc.perform(patch("/productOrder/" + create())
                        .contentType("application/xml")
                        .content("<ProductOrder type=\"ProductOrder\"><category>B2B</category></ProductOrder>"))
                .andExpect(status().isOk())
                .andExpect(content().contentType("application/xml")));
        assertTrue(xml.contains("<category>B2B</category>"));
    }

    @Test
    void xmlReplacesAWholeListEvenWhenThePatchHasOneItem() throws Exception {
        String id = create();
        patchOrder(id, "application/xml", """
                <ProductOrder type="ProductOrder" xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance">
                  <note type="Note"><text>first</text></note>
                  <note type="Note"><text>second</text></note>
                </ProductOrder>""").andExpect(status().isOk());
        patchOrder(id, "application/xml", """
                <ProductOrder type="ProductOrder" xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance">
                  <note type="Note"><text>only</text></note>
                </ProductOrder>""").andExpect(status().isOk());
        String body = body(mvc.perform(get("/productOrder/" + id)).andExpect(status().isOk()));
        assertEquals(1, json.readTree(body).at("/note").size());
        assertEquals("only", at(body, "/note/0/text"));
    }

    @Test
    void rejectsProtectedXmlFieldsAndLeavesTheOrderUnchanged() throws Exception {
        String id = create();
        for (String field : new String[]{"id", "href", "creationDate", "requestedInitialState"}) {
            String value = field.equals("requestedInitialState") ? "acknowledged" : "changed";
            patchOrder(id, "application/xml",
                    "<ProductOrder type=\"ProductOrder\"><" + field + ">" + value + "</" + field + "></ProductOrder>")
                    .andExpect(status().isBadRequest());
        }
        assertEquals("B2C", at(body(mvc.perform(get("/productOrder/" + id))), "/category"));
        assertEquals(id, at(body(mvc.perform(get("/productOrder/" + id))), "/id"));
    }

    @Test
    void rejectsUnsafeOrWrongXml() throws Exception {
        String id = create();
        patchOrder(id, "application/xml", "<!DOCTYPE x [<!ENTITY e SYSTEM \"file:///etc/passwd\">]>"
                + "<ProductOrder><category>&e;</category></ProductOrder>").andExpect(status().isBadRequest());
        patchOrder(id, "application/xml", "<Other/>").andExpect(status().isBadRequest());
        patchOrder(id, "application/xml", "<ProductOrder>").andExpect(status().isBadRequest());
        assertEquals("B2C", at(body(mvc.perform(get("/productOrder/" + id))), "/category"));
    }

    @Test
    void xmlPatchOfAMissingOrderReturnsNotFound() throws Exception {
        patchOrder("missing-order", "application/xml",
                "<ProductOrder type=\"ProductOrder\"><category>B2B</category></ProductOrder>")
                .andExpect(status().isNotFound())
                .andExpect(content().contentType("application/json"));
    }

    @Test
    void rejectsAnUnsupportedAcceptType() throws Exception {
        mvc.perform(patch("/productOrder/" + create())
                        .contentType("application/xml")
                        .accept("text/plain")
                        .content("<ProductOrder type=\"ProductOrder\"><category>B2B</category></ProductOrder>"))
                .andExpect(status().isNotAcceptable())
                .andExpect(content().contentType("application/json"));
    }

    @Test
    void refusesAnOversizedPatchAndLeavesTheOrderUnchanged() throws Exception {
        String id = create();
        String huge = "<ProductOrder type=\"ProductOrder\"><category>" + "x".repeat(3000) + "</category></ProductOrder>";
        mvc.perform(patch("/productOrder/" + id).contentType("application/xml").content(huge))
                .andExpect(status().isPayloadTooLarge())
                .andExpect(content().contentType("application/json"));
        assertEquals("B2C", at(body(mvc.perform(get("/productOrder/" + id))), "/category"));
    }

    @Test
    void rejectsBadPatches() throws Exception {
        String id = create();
        patchOrder(id, "application/yaml", "category: B2B").andExpect(status().isUnsupportedMediaType());
        patchOrder(id, "application/json", "{\"id\":\"other\"}").andExpect(status().isBadRequest());
        patchOrder(id, "application/json", "{\"state\":\"nonsense\"}").andExpect(status().isBadRequest());
        patchOrder(id, "application/json", "not json").andExpect(status().isBadRequest());
        patchOrder("missing", "application/json", "{}").andExpect(status().isNotFound());
    }

    @Test
    void cancelsAnOrderOnce() throws Exception {
        String id = create();
        String request = "{\"@type\":\"CancelProductOrder\",\"cancellationReason\":\"Duplicate\","
                + "\"productOrder\":{\"@type\":\"ProductOrderRef\",\"id\":\"" + id + "\"}}";
        String task = body(mvc.perform(post("/cancelProductOrder").contentType("application/json").content(request))
                .andExpect(status().isCreated()));
        assertEquals("done", at(task, "/state"));
        mvc.perform(get("/cancelProductOrder/" + at(task, "/id"))).andExpect(status().isOk());
        assertEquals("cancelled", at(body(mvc.perform(get("/productOrder/" + id))), "/state"));
        mvc.perform(post("/cancelProductOrder").contentType("application/json").content(request))
                .andExpect(status().isConflict());
    }

    @Test
    void deletesAnOrder() throws Exception {
        String id = create();
        mvc.perform(delete("/productOrder/" + id)).andExpect(status().isNoContent());
        mvc.perform(get("/productOrder/" + id)).andExpect(status().isNotFound());
    }

    @Test
    void managesSubscriptionsAndReceivesEvents() throws Exception {
        String hub = body(mvc.perform(post("/hub").contentType("application/json")
                        .content("{\"@type\":\"Hub\",\"callback\":\"http://localhost:1/none\",\"query\":\"eventType=None\"}"))
                .andExpect(status().isCreated()));
        mvc.perform(delete("/hub/" + at(hub, "/id"))).andExpect(status().isNoContent());
        mvc.perform(post("/hub").contentType("application/json").content("{\"callback\":\"file:///x\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/listener/productOrderCreateEvent").contentType("application/json")
                .content("{\"eventId\":\"1\"}")).andExpect(status().isNoContent());
    }

    private String create() throws Exception {
        return at(body(mvc.perform(post("/productOrder").contentType("application/json").content(ORDER))
                .andExpect(status().isCreated())), "/id");
    }

    private ResultActions patchOrder(String id, String contentType, String content) throws Exception {
        return mvc.perform(patch("/productOrder/" + id).contentType(contentType).content(content));
    }

    private static String body(ResultActions result) throws Exception {
        return result.andReturn().getResponse().getContentAsString();
    }

    private String at(String body, String pointer) throws Exception {
        return json.readTree(body).at(pointer).asText();
    }
}
