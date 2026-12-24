# Sources

The skill draws on the 225 sources below, grouped by topic and numbered. Each entry says what the skill
uses it for. Reference files cite them by author and year; this list gives the full details.

**How to use sources in answers**

1. Prefer the primary source for a claim about a structure or algorithm (the original paper, the language
   specification, the JDK source), then a standard textbook, then course notes.
2. When a bound, rule or definition is quoted, name its source in a short form ("CLRS ch. 17", "Pugh 1990",
   "CERT OBJ05-J").
3. Do not invent page numbers, editions or quotes. If unsure, cite the work without a page.
4. For Java behaviour, the API docs and OpenJDK source for the user's Java version win over any book.

The bibliographic details (authors, title, venue, volume, year) were written from the standard published
editions. Only 93–105, 192–203 and 206–220 were checked by machine against bibliographic databases (Crossref and OpenAIRE), so confirm any other
citation before relying on it in formal work.

## Algorithms and data structures: books

1. Cormen, Leiserson, Rivest & Stein. *Introduction to Algorithms*, 4th ed. MIT Press, 2022. — *main reference for bounds, proofs, augmentation (ch. 17), amortized analysis (ch. 16)*
2. Sedgewick & Wayne. *Algorithms*, 4th ed. Addison-Wesley, 2011. Booksite: algs4.cs.princeton.edu. — *Java implementations, left-leaning red-black trees, symbol tables*
3. Goodrich, Tamassia & Goldwasser. *Data Structures and Algorithms in Java*, 6th ed. Wiley, 2014. — *ADT-first Java design, positional lists, iterators*
4. Knuth. *The Art of Computer Programming, Vol. 1: Fundamental Algorithms*, 3rd ed. Addison-Wesley, 1997. — *linked structures, trees, analysis*
5. Knuth. *The Art of Computer Programming, Vol. 2: Seminumerical Algorithms*, 3rd ed. Addison-Wesley, 1997. — *random numbers, cycle detection (exercise 3.1-6)*
6. Knuth. *The Art of Computer Programming, Vol. 3: Sorting and Searching*, 2nd ed. Addison-Wesley, 1998. — *sorting, hashing, search trees*
7. Skiena. *The Algorithm Design Manual*, 3rd ed. Springer, 2020. — *problem-to-structure catalogue, design process, war stories*
8. Kleinberg & Tardos. *Algorithm Design*. Pearson, 2005. — *greedy exchange arguments, DP design, brute force as a baseline*
9. Dasgupta, Papadimitriou & Vazirani. *Algorithms*. McGraw-Hill, 2006. — *divide and conquer, graphs, DP*
10. Erickson. *Algorithms*. Self-published, 2019. jeffe.cs.illinois.edu/teaching/algorithms. — *recursion, backtracking, DP explained from recurrences*
11. Roughgarden. *Algorithms Illuminated*, Parts 1–4. Soundlikeyourself Publishing, 2017–2020. — *plain-language explanations of core algorithms*
12. Tarjan. *Data Structures and Network Algorithms*. SIAM, 1983. — *union-find, heaps, search trees, amortization*
13. Aho, Hopcroft & Ullman. *Data Structures and Algorithms*. Addison-Wesley, 1983. — *classic ADT treatment*
14. Weiss. *Data Structures and Algorithm Analysis in Java*, 3rd ed. Pearson, 2012. — *Java-specific analysis, splay trees, disjoint sets*
15. Mehlhorn & Sanders. *Algorithms and Data Structures: The Basic Toolbox*. Springer, 2008. — *engineering view, cache effects, priority queues*
16. Morin. *Open Data Structures (in Java)*. AU Press, 2013. opendatastructures.org. — *free Java text; skip lists, scapegoat trees, treaps*
17. Okasaki. *Purely Functional Data Structures*. Cambridge University Press, 1998. — *persistent and immutable design*
18. Bentley. *Programming Pearls*, 2nd ed. Addison-Wesley, 2000. — *back-of-the-envelope estimates, problem definition, binary search bugs*
19. Gusfield. *Algorithms on Strings, Trees, and Sequences*. Cambridge University Press, 1997. — *tries, suffix structures, string DP*
20. Herlihy, Shavit, Luchangco & Spear. *The Art of Multiprocessor Programming*, 2nd ed. Morgan Kaufmann, 2020. — *lock-free structures, linearizability*
21. Cormode & Yi. *Small Summaries for Big Data*. Cambridge University Press, 2020. — *sketches, approximate counting (Count-Min, HyperLogLog)*
22. Laaksonen. *Guide to Competitive Programming*, 2nd ed. Springer, 2020. — *problem patterns, range queries, worked examples*
23. Halim, Halim & Effendy. *Competitive Programming 4*. 2020. — *problem catalogue by technique*

## Mathematics for analysis

24. Graham, Knuth & Patashnik. *Concrete Mathematics*, 2nd ed. Addison-Wesley, 1994. — *sums, recurrences, asymptotics*
25. Lehman, Leighton & Meyer. *Mathematics for Computer Science*. MIT OpenCourseWare, 2017. — *induction, counting, probability*
26. Sedgewick & Flajolet. *An Introduction to the Analysis of Algorithms*, 2nd ed. Addison-Wesley, 2013. — *average-case analysis, generating functions*
27. Mitzenmacher & Upfal. *Probability and Computing*, 2nd ed. Cambridge University Press, 2017. — *hashing, balls into bins, Bloom filters*
28. Motwani & Raghavan. *Randomized Algorithms*. Cambridge University Press, 1995. — *treaps, skip lists, randomized quicksort*
29. Pólya. *How to Solve It*. Princeton University Press, 1945. — *the problem-understanding step of the design phase*
30. Bentley, Haken & Saxe. "A general method for solving divide-and-conquer recurrences." *SIGACT News* 12(3), 1980. — *the Master Theorem*
31. Akra & Bazzi. "On the solution of linear recurrence equations." *Computational Optimization and Applications* 10(2), 1998. — *recurrences beyond the Master Theorem*
32. Knuth. "Big Omicron and big Omega and big Theta." *SIGACT News* 8(2), 1976. — *definitions of O, Ω, Θ*
33. Tarjan. "Amortized computational complexity." *SIAM J. Algebraic and Discrete Methods* 6(2), 1985. — *amortized analysis (potential method)*

## Data structure papers

34. Adelson-Velsky & Landis. "An algorithm for the organization of information." *Soviet Mathematics Doklady* 3, 1962. — *AVL trees*
35. Guibas & Sedgewick. "A dichromatic framework for balanced trees." FOCS 1978. — *red-black trees*
36. Sedgewick. "Left-leaning Red-Black Trees." Princeton manuscript, 2008. — *the LLRB variant in `dsa/tree/RedBlackTree.java`*
37. Bayer & McCreight. "Organization and maintenance of large ordered indexes." *Acta Informatica* 1(3), 1972. — *B-trees*
38. Comer. "The Ubiquitous B-Tree." *ACM Computing Surveys* 11(2), 1979. — *B+ trees and variants*
39. Sleator & Tarjan. "Self-adjusting binary search trees." *JACM* 32(3), 1985. — *splay trees*
40. Seidel & Aragon. "Randomized search trees." *Algorithmica* 16, 1996. — *treaps (the leaderboard case study)*
41. Pugh. "Skip lists: a probabilistic alternative to balanced trees." *CACM* 33(6), 1990. — *skip lists*
42. Williams. "Algorithm 232: Heapsort." *CACM* 7(6), 1964. — *binary heaps*
43. Floyd. "Algorithm 245: Treesort 3." *CACM* 7(12), 1964. — *O(n) heap construction*
44. Fredman & Tarjan. "Fibonacci heaps and their uses in improved network optimization algorithms." *JACM* 34(3), 1987. — *decrease-key heaps*
45. Bloom. "Space/time trade-offs in hash coding with allowable errors." *CACM* 13(7), 1970. — *Bloom filters*
46. Fredkin. "Trie memory." *CACM* 3(9), 1960. — *tries*
47. Morrison. "PATRICIA—Practical Algorithm To Retrieve Information Coded in Alphanumeric." *JACM* 15(4), 1968. — *radix trees*
48. Fenwick. "A new data structure for cumulative frequency tables." *Software: Practice and Experience* 24(3), 1994. — *Fenwick trees*
49. Galler & Fischer. "An improved equivalence algorithm." *CACM* 7(5), 1964. — *union-find*
50. Tarjan. "Efficiency of a good but not linear set union algorithm." *JACM* 22(2), 1975. — *union-find bound α(n)*
51. Carter & Wegman. "Universal classes of hash functions." *JCSS* 18(2), 1979. — *universal hashing*
52. Fredman, Komlós & Szemerédi. "Storing a sparse table with O(1) worst case access time." *JACM* 31(3), 1984. — *perfect hashing*
53. Pagh & Rodler. "Cuckoo hashing." *Journal of Algorithms* 51(2), 2004. — *cuckoo hashing*
54. Celis, Larson & Munro. "Robin Hood hashing." FOCS 1985. — *open addressing variance*
55. Driscoll, Sarnak, Sleator & Tarjan. "Making data structures persistent." *JCSS* 38(1), 1989. — *persistent structures*
56. Bentley. "Multidimensional binary search trees used for associative searching." *CACM* 18(9), 1975. — *k-d trees*
57. Manber & Myers. "Suffix arrays: a new method for on-line string searches." *SIAM J. Computing* 22(5), 1993. — *suffix arrays*
58. Boehm, Atkinson & Plass. "Ropes: an alternative to strings." *Software: Practice and Experience* 25(12), 1995. — *ropes*
59. Frigo, Leiserson, Prokop & Ramachandran. "Cache-oblivious algorithms." FOCS 1999. — *memory hierarchy and data layout*
60. Varghese & Lauck. "Hashed and hierarchical timing wheels: data structures for the efficient implementation of a timer facility." SOSP 1987. — *timer queue case study*
61. Shah, Mitra & Matani. "An O(1) algorithm for implementing the LFU cache eviction scheme." Technical report, 2010. — *LFU cache case study*
62. Megiddo & Modha. "ARC: A self-tuning, low overhead replacement cache." USENIX FAST 2003. — *cache policies beyond LRU/LFU*
63. Einziger, Friedman & Manes. "TinyLFU: A highly efficient cache admission policy." *ACM Transactions on Storage* 13(4), 2017. — *frequency-aware caches (Caffeine)*
64. Cormode & Muthukrishnan. "An improved data stream summary: the count-min sketch and its applications." *Journal of Algorithms* 55(1), 2005. — *approximate top-k (design-before-code example)*
65. Flajolet, Fusy, Gandouet & Meunier. "HyperLogLog: the analysis of a near-optimal cardinality estimation algorithm." AofA 2007. — *approximate distinct counts*
66. Misra & Gries. "Finding repeated elements." *Science of Computer Programming* 2(2), 1982. — *heavy hitters, majority*
67. Boyer & Moore. "MJRTY—a fast majority vote algorithm." In *Automated Reasoning: Essays in Honor of Woody Bledsoe*, Kluwer, 1991. — *worked example 5*
68. Treiber. "Systems programming: Coping with parallelism." IBM Research Report RJ 5118, 1986. — *lock-free stack*
69. Michael & Scott. "Simple, fast, and practical non-blocking and blocking concurrent queue algorithms." PODC 1996. — *lock-free queue (`ConcurrentLinkedQueue`)*

## Algorithm papers

70. Dijkstra. "A note on two problems in connexion with graphs." *Numerische Mathematik* 1, 1959. — *shortest paths*
71. Kruskal. "On the shortest spanning subtree of a graph and the traveling salesman problem." *Proc. AMS* 7(1), 1956. — *MST*
72. Prim. "Shortest connection networks and some generalizations." *Bell System Technical Journal* 36(6), 1957. — *MST*
73. Kahn. "Topological sorting of large networks." *CACM* 5(11), 1962. — *topological sort*
74. Tarjan. "Depth-first search and linear graph algorithms." *SIAM J. Computing* 1(2), 1972. — *DFS, strongly connected components*
75. Hart, Nilsson & Raphael. "A formal basis for the heuristic determination of minimum cost paths." *IEEE Trans. SSC* 4(2), 1968. — *A* search*
76. Bellman. "On a routing problem." *Quarterly of Applied Mathematics* 16(1), 1958. — *Bellman–Ford*
77. Floyd. "Algorithm 97: Shortest path." *CACM* 5(6), 1962. — *all-pairs shortest paths*
78. Hoare. "Quicksort." *The Computer Journal* 5(1), 1962. — *quicksort*
79. Hoare. "Algorithm 65: Find." *CACM* 4(7), 1961. — *quickselect*
80. Bentley & McIlroy. "Engineering a sort function." *Software: Practice and Experience* 23(11), 1993. — *practical quicksort, three-way partitioning*
81. McIlroy. "A killer adversary for quicksort." *Software: Practice and Experience* 29(4), 1999. — *adversarial input*
82. Musser. "Introspective sorting and selection algorithms." *Software: Practice and Experience* 27(8), 1997. — *introsort*
83. Peters. "listsort.txt" (Timsort description). CPython source, 2002. — *Timsort, used by `List.sort` for objects*
84. Wild & Nebel. "Average case analysis of Java 7's dual pivot quicksort." ESA 2012. — *`Arrays.sort` for primitives*
85. de Gouw, Rot, de Boer, Bubel & Hähnle. "OpenJDK's java.utils.Collection.sort() is broken: the good, the bad and the worst case." CAV 2015. — *why formal invariants matter*
86. Auger, Jugé, Nicaud & Pivoteau. "On the worst-case complexity of TimSort." ESA 2018. — *Timsort bounds*
87. Bentley. "Programming pearls: algorithm design techniques." *CACM* 27(9), 1984. — *maximum subarray (Kadane), brute force to linear*
88. Bellman. *Dynamic Programming*. Princeton University Press, 1957. — *DP*
89. Wagner & Fischer. "The string-to-string correction problem." *JACM* 21(1), 1974. — *edit distance*
90. Hirschberg. "A linear space algorithm for computing maximal common subsequences." *CACM* 18(6), 1975. — *LCS in linear space*
91. Knuth, Morris & Pratt. "Fast pattern matching in strings." *SIAM J. Computing* 6(2), 1977. — *string search*
92. Karp & Rabin. "Efficient randomized pattern-matching algorithms." *IBM J. Research and Development* 31(2), 1987. — *rolling hashes*
93. Ford & Fulkerson. "Maximal flow through a network." *Canadian Journal of Mathematics* 8, 1956. — *max-flow min-cut theorem*
94. Dinitz. "Dinitz' algorithm: the original version and Even's version." *Theoretical Computer Science: Essays in Memory of Shimon Even*, Springer, 2006. — *the 1970 flow algorithm known as Dinic's*
95. Hopcroft & Karp. "An n^(5/2) algorithm for maximum matchings in bipartite graphs." *SIAM J. Computing* 2(4), 1973. — *bipartite matching*
96. Berge. "Two theorems in graph theory." *PNAS* 43(9), 1957. — *augmenting paths*
97. Hopcroft & Tarjan. "Algorithm 447: efficient algorithms for graph manipulation." *CACM* 16(6), 1973. — *bridges, articulation points*
98. Hierholzer. "Ueber die Möglichkeit, einen Linienzug ohne Wiederholung und ohne Unterbrechung zu umfahren." *Mathematische Annalen* 6, 1873. — *Euler paths*
99. Bender & Farach-Colton. "The LCA problem revisited." LATIN 2000. — *lowest common ancestors*
100. Karp. "Reducibility among combinatorial problems." *Complexity of Computer Computations*, Plenum, 1972. — *NP-hardness of colouring and Hamiltonian cycles*
101. Brélaz. "New methods to color the vertices of a graph." *CACM* 22(4), 1979. — *DSATUR*
102. Held & Karp. "A dynamic programming approach to sequencing problems." *J. SIAM* 10(1), 1962. — *exact travelling salesman*
103. Croes. "A method for solving traveling-salesman problems." *Operations Research* 6(6), 1958. — *2-opt*
104. Brin & Page. "The anatomy of a large-scale hypertextual Web search engine." *Computer Networks and ISDN Systems* 30, 1998. — *PageRank*
105. Hogan et al. "Knowledge graphs." *ACM Computing Surveys* 54(4), 2021. — *knowledge graphs*

## Software design: books

106. Gamma, Helm, Johnson & Vlissides. *Design Patterns: Elements of Reusable Object-Oriented Software*. Addison-Wesley, 1994. — *the 23 patterns (`gof/`)*
107. Bloch. *Effective Java*, 3rd ed. Addison-Wesley, 2018. — *class design, generics, equals/hashCode, immutability*
108. Liskov & Guttag. *Program Development in Java: Abstraction, Specification, and Object-Oriented Design*. Addison-Wesley, 2000. — *specification first, rep invariants, abstraction functions*
109. Meyer. *Object-Oriented Software Construction*, 2nd ed. Prentice Hall, 1997. — *design by contract*
110. Ousterhout. *A Philosophy of Software Design*, 2nd ed. Yaknyam Press, 2021. — *deep modules, complexity, design it twice*
111. Martin. *Agile Software Development: Principles, Patterns, and Practices*. Prentice Hall, 2002. — *SOLID*
112. Martin. *Clean Code*. Prentice Hall, 2008. — *functions, names, small classes*
113. Martin. *Clean Architecture*. Prentice Hall, 2017. — *dependency rule, boundaries*
114. Fowler. *Refactoring*, 2nd ed. Addison-Wesley, 2018. — *code smells and refactorings*
115. McConnell. *Code Complete*, 2nd ed. Microsoft Press, 2004. — *construction practices, pseudocode programming process, reviews*
116. Hunt & Thomas. *The Pragmatic Programmer*, 20th anniversary ed. Addison-Wesley, 2019. — *DRY, orthogonality, tracer bullets*
117. Kernighan & Pike. *The Practice of Programming*. Addison-Wesley, 1999. — *simplicity, interfaces, testing*
118. Beck. *Test-Driven Development: By Example*. Addison-Wesley, 2002. — *TDD as a design approach*
119. Freeman & Pryce. *Growing Object-Oriented Software, Guided by Tests*. Addison-Wesley, 2009. — *outside-in TDD, roles and mocks*
120. Feathers. *Working Effectively with Legacy Code*. Prentice Hall, 2004. — *seams, characterization tests*
121. Evans. *Domain-Driven Design*. Addison-Wesley, 2003. — *entities, value objects, layering*
122. Wirfs-Brock & McKean. *Object Design: Roles, Responsibilities, and Collaborations*. Addison-Wesley, 2003. — *responsibility-driven design*
123. Larman. *Applying UML and Patterns*, 3rd ed. Prentice Hall, 2004. — *GRASP responsibility assignment*
124. Wlaschin. *Domain Modeling Made Functional*. Pragmatic Bookshelf, 2018. — *making illegal states unrepresentable*
125. Stepanov & McJones. *Elements of Programming*. Addison-Wesley, 2009. — *generic programming*
126. Dijkstra. *A Discipline of Programming*. Prentice Hall, 1976. — *deriving programs from invariants*
127. Gries. *The Science of Programming*. Springer, 1981. — *loop invariants, program derivation*
128. Freeman & Robson. *Head First Design Patterns*, 2nd ed. O'Reilly, 2020. — *beginner-friendly pattern explanations*
129. Bass, Clements & Kazman. *Software Architecture in Practice*, 4th ed. Addison-Wesley, 2021. — *quality attributes, trade-off analysis*
130. Brooks. *The Mythical Man-Month*, anniversary ed. Addison-Wesley, 1995. — *conceptual integrity, "No Silver Bullet"*

## Software design: papers, talks and articles

131. Parnas. "On the criteria to be used in decomposing systems into modules." *CACM* 15(12), 1972. — *information hiding*
132. Wirth. "Program development by stepwise refinement." *CACM* 14(4), 1971. — *top-down design*
133. Dijkstra. "The humble programmer." *CACM* 15(10), 1972. — *intellectual manageability*
134. Hoare. "An axiomatic basis for computer programming." *CACM* 12(10), 1969. — *pre/postconditions*
135. Floyd. "Assigning meanings to programs." *Proc. Symposia in Applied Mathematics* 19, 1967. — *invariants*
136. Liskov & Zilles. "Programming with abstract data types." *SIGPLAN Notices* 9(4), 1974. — *abstract data types*
137. Liskov & Wing. "A behavioral notion of subtyping." *ACM TOPLAS* 16(6), 1994. — *Liskov substitution principle*
138. Meyer. "Applying 'design by contract'." *IEEE Computer* 25(10), 1992. — *contracts*
139. Stevens, Myers & Constantine. "Structured design." *IBM Systems Journal* 13(2), 1974. — *coupling and cohesion*
140. Beck & Cunningham. "A laboratory for teaching object-oriented thinking." OOPSLA 1989. — *CRC cards*
141. Claessen & Hughes. "QuickCheck: a lightweight tool for random testing of Haskell programs." ICFP 2000. — *property-based testing*
142. Hughes. "Why functional programming matters." *The Computer Journal* 32(2), 1989. — *modularity through composition*
143. McCabe. "A complexity measure." *IEEE TSE* SE-2(4), 1976. — *cyclomatic complexity*
144. Brooks. "No silver bullet: essence and accidents of software engineering." *IEEE Computer* 20(4), 1987. — *essential vs accidental complexity*
145. Bloch. "How to design a good API and why it matters." OOPSLA 2006 Companion. — *API design checklist*
146. Nygard. "Documenting architecture decisions." Cognitect blog, 2011. — *decision records in the design phase*
147. Cockburn. "Hexagonal architecture." alistair.cockburn.us, 2005. — *ports and adapters*
148. Bernhardt. "Boundaries." Talk, SCNA 2012. — *functional core, imperative shell*
149. Minsky. "Effective ML Revisited." Jane Street Tech Blog, 2011. — *make illegal states unrepresentable*
150. Acton. "Data-Oriented Design and C++." CppCon 2014 keynote. — *data-oriented design*
151. Drepper. "What every programmer should know about memory." Red Hat, 2007. — *caches, memory layout*
152. Sweller & Cooper. "The use of worked examples as a substitute for problem solving in learning algebra." *Cognition and Instruction* 2(1), 1985. — *why the skill teaches through worked examples*

## Code review and quality

153. Fagan. "Design and code inspections to reduce errors in program development." *IBM Systems Journal* 15(3), 1976. — *design and code inspections*
154. Bacchelli & Bird. "Expectations, outcomes, and challenges of modern code review." ICSE 2013. — *what reviews find*
155. Sadowski, Söderberg, Church, Sipko & Bacchelli. "Modern code review: a case study at Google." ICSE-SEIP 2018. — *review practice at scale*
156. Google. *Engineering Practices Documentation* ("How to do a code review"). google.github.io/eng-practices. — *review standard*
157. Google. *Java Style Guide*. google.github.io/styleguide/javaguide.html. — *formatting and naming*

## Java platform

158. Gosling, Joy, Steele, Bracha, Buckley, Smith & Bierman. *The Java Language Specification, Java SE 21 Edition*. Oracle, 2023. — *language rules*
159. Oracle. *Java SE 21 API Specification* (docs.oracle.com/en/java/javase/21/docs/api). — *collections contracts, `System.nanoTime`, `PriorityQueue`*
160. OpenJDK source code (github.com/openjdk/jdk). — *how `HashMap`, `TreeMap`, `ArrayList` are implemented*
161. Goetz, Peierls, Bloch, Bowbeer, Holmes & Lea. *Java Concurrency in Practice*. Addison-Wesley, 2006. — *thread-safety policies*
162. Manson, Pugh & Adve. "The Java memory model." POPL 2005. — *happens-before*
163. Lea. "A Java fork/join framework." ACM Java Grande 2000. — *parallel divide and conquer*
164. Naftalin & Wadler. *Java Generics and Collections*. O'Reilly, 2006. — *wildcards, PECS*
165. Oaks. *Java Performance*, 2nd ed. O'Reilly, 2020. — *JIT, GC, measuring*
166. JEP 180: Handle Frequent HashMap Collisions with Balanced Trees (openjdk.org/jeps/180). — *tree bins in `HashMap`*
167. JEP 395: Records; JEP 409: Sealed Classes; JEP 441: Pattern Matching for switch (openjdk.org/jeps). — *type-driven design in modern Java*
168. JEP 431: Sequenced Collections (openjdk.org/jeps/431). — *`SequencedCollection` in Java 21*
169. OpenJDK JMH, the Java Microbenchmark Harness (github.com/openjdk/jmh). — *measuring before optimizing*
170. OpenJDK JOL, Java Object Layout (github.com/openjdk/jol). — *object sizes in `java-memory-model.md`*

## Security

171. SEI CERT Oracle Coding Standard for Java (wiki.sei.cmu.edu/confluence/display/java). — *rule IDs in `security/`*
172. Long, Mohindra, Seacord, Sutherland & Svoboda. *Java Coding Guidelines: 75 Recommendations for Reliable and Secure Programs*. Addison-Wesley, 2013. — *secure design guidance*
173. Oracle. *Secure Coding Guidelines for Java SE* (oracle.com/java/technologies/javase/seccodeguide.html). — *Java-specific security rules*
174. OWASP. *Top 10:2025*. — *web risk categories*
175. MITRE. *2025 CWE Top 25 Most Dangerous Software Weaknesses* (cwe.mitre.org). — *CWE IDs*
176. OWASP. *Application Security Verification Standard (ASVS)* and *Cheat Sheet Series* (cheatsheetseries.owasp.org). — *verification requirements, fixes*
177. NIST. *SP 800-63B: Digital Identity Guidelines, Authentication and Lifecycle Management*. — *password storage and authentication*
178. Crosby & Wallach. "Denial of service via algorithmic complexity attacks." USENIX Security 2003. — *hash flooding, worst-case inputs*
179. Klink & Wälde. "Efficient denial of service attacks on web application platforms." 28C3, 2011. — *hash collision attacks in practice*
180. Aumasson & Bernstein. "SipHash: a fast short-input PRF." INDOCRYPT 2012. — *keyed hashing against flooding*

## Courses and online references

181. MIT 6.006 *Introduction to Algorithms* (MIT OpenCourseWare, Spring 2020). — *lecture notes and problem sets*
182. MIT 6.851 *Advanced Data Structures*, Demaine (MIT OpenCourseWare, Spring 2012). — *persistence, dynamic optimality, succinct structures*
183. Stanford CS166 *Data Structures* (web.stanford.edu/class/cs166). — *range queries, amortization, randomized structures*
184. Princeton *Algorithms*, Parts I–II, Sedgewick & Wayne (Coursera) and algs4.cs.princeton.edu. — *Java code and visual traces*
185. Black (ed.). *Dictionary of Algorithms and Data Structures*. NIST (xlinux.nist.gov/dads). — *definitions*
186. CP-Algorithms (cp-algorithms.com). — *implementations of advanced structures and algorithms*
187. VisuAlgo (visualgo.net), Halim et al. — *animations to accompany explanations*
188. Galles. *Data Structure Visualizations*, University of San Francisco (cs.usfca.edu/~galles/visualization). — *step-by-step animations*
189. OpenDSA (opendsa.org). — *interactive DS&A textbook*

## Operating systems

190. Silberschatz, Galvin & Gagne. *Operating System Concepts*, 10th ed. Wiley, 2018. — *worked examples in the `dsa.os` tests*
191. Arpaci-Dusseau & Arpaci-Dusseau. *Operating Systems: Three Easy Pieces* (ostep.org). — *scheduling, paging, journaling*
192. Corbató, Merwin-Daggett & Daley. "An experimental time-sharing system." AFIPS Spring Joint Computer Conference, 1962. — *multilevel feedback*
193. Coffman, Elphick & Shoshani. "System deadlocks." *ACM Computing Surveys* 3(2), 1971. — *the four conditions*
194. Belady. "A study of replacement algorithms for a virtual-storage computer." *IBM Systems Journal* 5(2), 1966. — *optimal replacement*
195. Belady, Nelson & Shedler. "An anomaly in space-time characteristics of certain programs running in a paging machine." *CACM* 12(6), 1969. — *more memory, more faults*
196. Denning. "The working set model for program behavior." *CACM* 11(5), 1968. — *thrashing*
197. Knowlton. "A fast storage allocator." *CACM* 8(10), 1965. — *buddy allocator*
198. Peterson. "Myths about the mutual exclusion problem." *Information Processing Letters* 12(3), 1981. — *mutual exclusion for two threads*
199. Lamport. "How to make a multiprocessor computer that correctly executes multiprocess programs." *IEEE Transactions on Computers* C-28(9), 1979. — *sequential consistency*
200. Hoare. "Monitors: an operating system structuring concept." *CACM* 17(10), 1974. — *condition variables*
201. Ritchie & Thompson. "The UNIX time-sharing system." *CACM* 17(7), 1974. — *inodes, directories*
202. McKusick, Joy, Leffler & Fabry. "A fast file system for UNIX." *ACM Transactions on Computer Systems* 2(3), 1984. — *layout on disk*
203. Pillai et al. "All file systems are not created equal: on the complexity of crafting crash-consistent applications." OSDI 2014. — *saving files safely*
204. Dijkstra. "Cooperating sequential processes." EWD123, 1965. — *semaphores, the banker's algorithm*
205. Linux man-pages: fsync(2), rename(2), write(2), signal-safety(7) (man7.org). — *what the system promises*

## Engineering practice and ideas

206. Athanassoulis, Kester, Maas, Stoica, Idreos, Ailamaki & Callaghan. "Designing access methods: the RUM conjecture." EDBT 2016. — *read, update and memory cost*
207. Codd. "A relational model of data for large shared data banks." *CACM* 13(6), 1970. — *every fact has one home*
208. Shannon. "A mathematical theory of communication." *Bell System Technical Journal* 27(3), 1948. — *information and lower bounds*
209. Knuth. "Structured programming with go to statements." *ACM Computing Surveys* 6(4), 1974. — *when to optimize*
210. Amdahl. "Validity of the single processor approach to achieving large scale computing capabilities." AFIPS Spring Joint Computer Conference, 1967. — *limit of a speed-up*
211. Little. "A proof for the queuing formula: L = λW." *Operations Research* 9(3), 1961. — *sizing pools and queues*
212. Dean & Barroso. "The tail at scale." *CACM* 56(2), 2013. — *rare slow calls add up*
213. Klein. "Performing a project premortem." *Harvard Business Review* 85(9), 2007. — *imagine that it failed*
214. Buehler, Griffin & Ross. "Exploring the 'planning fallacy'." *Journal of Personality and Social Psychology* 67(3), 1994. — *estimating*
215. Naur. "Programming as theory building." *Microprocessing and Microprogramming* 15(5), 1985. — *why reasons must be passed on*
216. Saltzer, Reed & Clark. "End-to-end arguments in system design." *ACM Transactions on Computer Systems* 2(4), 1984. — *check at the end*
217. Zeller. "Yesterday, my program worked. Today, it does not. Why?" ESEC/FSE 1999. — *delta debugging (`dsa.ideas.SmallestFailure`)*
218. Lawrie, Morrell, Feild & Binkley. "What's in a name? A study of identifiers." ICPC 2006. — *full words, abbreviations, single letters*
219. Buse & Weimer. "Learning a metric for code readability." *IEEE TSE* 36(4), 2010. — *what readers agree on*
220. Lehman. "Programs, life cycles, and laws of software evolution." *Proceedings of the IEEE* 68(9), 1980. — *programs in use must change*
221. Hickey. "Simple Made Easy." Talk, Strange Loop 2011. — *simple is not the same as easy*
222. Pike. "Notes on Programming in C." 1989. — *data dominates*
223. Metz. "The Wrong Abstraction." sandimetz.com, 2016. — *when a copy is cheaper*
224. Chesterton. *The Thing*. Sheed & Ward, 1929. — *the fence: know the reason before you remove something*
225. Cook. "How Complex Systems Fail." University of Chicago, 1998. — *failures have several causes*
