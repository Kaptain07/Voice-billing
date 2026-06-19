from app.gstengine.rules import rate_for_hsn, latest_version


def test_rate_resolved_by_prefix():
    assert rate_for_hsn("3401") == 18
    assert rate_for_hsn("1101") == 5


def test_unknown_hsn_returns_none():
    assert rate_for_hsn("9999") is None


def test_published_version_present():
    v = latest_version()
    assert v.state == "PUBLISHED"
    assert v.version_id.startswith("gstv-")
