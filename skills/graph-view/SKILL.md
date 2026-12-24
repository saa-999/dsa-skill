---
name: graph-view
description: "Use whenever the user asks to draw, show or visualize (ارسم) something with nodes and edges, however small: a graph, roads, dependencies, the build order of modules, a state machine, or how BFS, DFS, Dijkstra or a topological order works. Makes an interactive offline HTML page that walks through the algorithm step by step. Use it instead of a text or Mermaid drawing."
---

# graph-view: watch the algorithm on your own graph

One HTML file comes out. It opens in any browser, works without the internet, and sends nothing anywhere. It needs Node.js 20 or newer and
uses no other package.

```
node "${CLAUDE_SKILL_DIR}/scripts/graph-view.mjs" graph.txt --out graph.html --algorithm dijkstra --start A --title "..." --lang ar
```

`--lang` is `en` or `ar`. The user can change the algorithm and the start in the page itself. An existing file is replaced only with `--force`.

## The input

One edge per line. Use `->` when the direction matters and `--` when it does not. The number is the weight and may be left out:

```
A -> B 5
B -> C 2
```

JSON (`{"A": ["B"]}`, or `{"edges": [{"from": "A", "to": "B", "weight": 5}]}`) and simple Graphviz DOT work too. The limits are 200 nodes and
1,000 edges. For more, draw the part the question is about.

## Steps

1. **Decide what a node and an edge mean**, and tell the user in one sentence. When the graph comes from code or data, read it from there
   with a small script, and do not type it from memory.
2. **Check the direction.** For a build or task order, the arrow goes from what comes **first** to what needs it: "app needs auth" is
   `auth -> app`. Most dependency files say it the other way round, so turn them.
3. Pick the algorithm by the question:

   | Question | Algorithm |
   |---|---|
   | Fewest steps, what can be reached | `bfs` |
   | Follow one path to its end, explore a maze | `dfs` |
   | Cheapest route, weights of 0 or more | `dijkstra` |
   | What comes first, is there a cycle | `topological` |

4. **Write the page** where the user asked. Otherwise use the project folder, and say where it is. Leave no other file behind: pass the edges
   on standard input with `-` as the file name, or delete your edge list afterwards.
5. Tell the answer in words too, such as the order or the route: the page explains it, it does not replace the answer.

If the program reports a cycle in a topological order, name the nodes in it. That is usually what the user needs to know.
