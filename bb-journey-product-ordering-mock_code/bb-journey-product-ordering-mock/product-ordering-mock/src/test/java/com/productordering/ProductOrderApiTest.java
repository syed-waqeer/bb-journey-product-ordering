@SpringBootTest(properties = "product-ordering.max-request-bytes=2048")
        String listed = ORDER.replace("CSA-1", "CSA-LIST");
        mvc.perform(post("/productOrder").contentType("application/json").content(listed)).andExpect(status().isCreated());
        mvc.perform(post("/productOrder").contentType("application/json").content(listed)).andExpect(status().isCreated());
        String body = body(mvc.perform(get("/productOrder?limit=1&fields=category&CSAId=CSA-LIST&state=acknowledged,held"))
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
