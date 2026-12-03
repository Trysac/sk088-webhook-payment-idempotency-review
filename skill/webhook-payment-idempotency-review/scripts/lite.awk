# SK088 lite checks R01, R04, R05 for one Kotlin/Java file. Reads only; prints file:line: RULE message.
function report(n, rule, msg) {
  print file ":" n ": " rule " " msg
}
function is_call(text) {
  if (text ~ /[a-z0-9_]*(charge|payment|refund|payout|gateway)[a-z0-9_]*[.](create[a-z0-9_]*|charge[a-z0-9_]*|capture[a-z0-9_]*|refund[a-z0-9_]*|payout[a-z0-9_]*|pay)[(]/) return 1
  if (text ~ /[.](createcharge|chargecard|createpayment[a-z0-9_]*|capturepayment)[(]/) return 1
  if (text ~ /[.](post|exchange|postfor[a-z0-9_]*)[(].*[\/](charges|payment_intents|payments|refunds)/) return 1
  return 0
}
{
  if ($0 ~ /^[ \t]*(\/\/|\/\*|\*)/) next
  low = tolower($0)
  if (endpoint == 0 && ($0 ~ /@(PostMapping|RequestMapping|POST)/ || low ~ /(^|[^.a-z0-9_])post[ \t]*[(]/)) endpoint = NR
  if (low ~ /webhook|event/) mention = 1
  if (low ~ /hmac|verify[a-z0-9_]*[(]|constructevent|isequal|mac[.]getinstance|signature[a-z0-9_]*[(]/) signed = 1
  if (low ~ /processed_?events?|alreadyprocessed|isduplicate|dedup|inbox|on conflict|insertignore|putifabsent|setifabsent|existsby[a-z0-9_]*event|seenevents?/) dedup = 1
  if (low ~ /idempotency[-_ ]?key/) keys[NR] = 1
  if (low !~ /fun |import / && is_call(low)) calls[NR] = 1
}
END {
  if (endpoint > 0 && mention) {
    if (!signed) report(endpoint, "SK088-R01", "Webhook receiver has no signature verification.")
    if (!dedup) report(endpoint, "SK088-R04", "No deduplication by event id; retried events run twice.")
  }
  for (n = 1; n <= NR; n++) {
    if (calls[n]) {
      ok = 0
      for (k = n - 3; k <= n + 12; k++) {
        if (keys[k]) ok = 1
      }
      if (!ok) report(n, "SK088-R05", "Payment call without an idempotency key.")
    }
  }
}
