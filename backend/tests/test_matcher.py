from app.inventory import match


def test_alias_matches_product():
    res = match("aata")
    assert res["band"] in ("auto", "suggest")
    assert res["candidates"][0]["name"].lower().find("atta") != -1


def test_unknown_term_is_manual():
    res = match("zzzqqq")
    assert res["band"] == "manual"
