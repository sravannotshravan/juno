"""Questions about the assistant itself are recognised, ordinary ones are not."""
import os, re, sys
s = open(os.path.dirname(os.path.abspath(__file__)) + "/../bin/qwen-chat-link", encoding="utf8").read(); i = s.index("ABOUT_SELF = re.compile"); n = {"re": re}; exec(s[i:s.index("\n", i)], n); A = n["ABOUT_SELF"]
Y = ["How could you improve yourself?", "Which model are you?", "what models can I use", "how do you work?", "what are your limits", "does this setup need internet?"]
N = ["can you make a table of fruits", "what is the capital of Japan?", "do you think it will rain?", "how do I improve my resume", "fix my code"]
bad = [t for t in Y if not A.search(t)] + [t for t in N if A.search(t)]
sys.exit(f"wrong: {bad}" if bad else 0)
