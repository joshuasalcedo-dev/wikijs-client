# Search and graph

`wikijs graph` keeps a copy of the wiki in a small database on your computer, with pages, folders, tags, glossary terms and files, and
how they are connected. It updates itself when you use it.

```bash
wikijs graph search deploy library        # the passages that fit best
wikijs graph neighbors guides/install     # what a page, tag or term is connected to
wikijs graph path "Install" "Deployment"  # how two of them are connected
wikijs graph overview                     # main pages, groups, and pages without links
```

There is one copy for each account, with only what that account may read. [AI tools](/ai) have the same as tools of their MCP server.
