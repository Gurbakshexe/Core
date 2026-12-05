# Colour and text formatting

All colour handling goes through one class: `exe.gurbaksh.core.utils.ColorUtils`.
No other class may translate colours. Do not call `ChatColor.translateAlternateColorCodes`
or write a regex for `&#RRGGBB` anywhere else.

## Supported input (formats can be mixed in one string)

| Format | Examples |
|---|---|
| HEX | `#FF5555`, `&#FF5555`, `<#FF5555>`, `&x&F&F&5&5&5&5` |
| Legacy colours | `&0`-`&9`, `&a`-`&f` (the section sign works too) |
| Legacy formats | `&k` obfuscated, `&l` bold, `&m` strikethrough, `&n` underline, `&o` italic, `&r` reset |
| MiniMessage | `<red>`, `<bold>`, `<gradient:#FF0000:#0000FF>`, `<rainbow>`, ... |
| Old gradient syntax (kept for existing Shop configs) | `&#gradient(FF0000:0000FF)text&#end-gradient` |

Invalid HEX values (`&#GGGGGG`, `&#FFF`) and unknown tags are left as literal text instead of throwing.
A legacy colour code resets active formatting (as in vanilla); a legacy format code does not.

## API

| Method | Returns | Use for |
|---|---|---|
| `color(String)` | legacy `§` string, `""` for null | APIs that still need a `String` |
| `color(List<String>)` | new `List<String>` | lore, multi-line messages |
| `component(String)` | Adventure `Component` | `sendMessage`, titles, action bars, GUI titles, item names |
| `components(List<String>)` | new `List<Component>` | lore on component APIs |
| `stripColors(String)` / `stripColors(Component)` | plain text | comparisons, logging, length checks |
| `escape(String)` | text with MiniMessage tags neutralised | **any untrusted text** (chat, names) before it is formatted |

The class never touches Bukkit and is safe on any thread, including Folia region threads and async tasks.
`color(...)` accepts already coloured text, so it is safe to call twice.

## Admin examples

```yaml
messages:
  prefix: "<gradient:#8A2BE2:#DA70D6><bold>MyPlugin</bold></gradient> &8»"
  error: "%prefix% &#FF5555Something went wrong!"
  info: "%prefix% <#55AAFF>This is a HEX message!"
  legacy: "&6Gold &lBold &cRed &rNormal"
```

`%prefix%` substitution is done by each module's `LangManager` before the text reaches `ColorUtils`.
