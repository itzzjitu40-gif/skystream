import 'package:flutter/material.dart';
import 'package:flutter/services.dart';

typedef MihonMap = Map<String, dynamic>;

class MihonBridge {
  static const _channel = MethodChannel('dev.akash.skystream/mihon');

  static Future<List<MihonMap>> getExtensions() async {
    final res = await _channel.invokeMethod<List<dynamic>>('getExtensions');
    if (res == null) return [];
    return res.map((e) => MihonMap.from(e as Map)).toList();
  }

  static Future<List<MihonMap>> search(
    String sourceId,
    String query, {
    int page = 1,
  }) async {
    final res = await _channel.invokeMethod<List<dynamic>>('search', {
      'sourceId': sourceId,
      'query': query,
      'page': page,
    });
    if (res == null) return [];
    return res.map((e) => MihonMap.from(e as Map)).toList();
  }

  static Future<List<MihonMap>> getChapters(
    String sourceId,
    String mangaUrl,
    String mangaTitle,
  ) async {
    final res = await _channel.invokeMethod<List<dynamic>>('getChapters', {
      'sourceId': sourceId,
      'mangaUrl': mangaUrl,
      'mangaTitle': mangaTitle,
    });
    if (res == null) return [];
    return res.map((e) => MihonMap.from(e as Map)).toList();
  }

  static Future<List<String>> getPages(
    String sourceId,
    String chapterUrl,
    String chapterName,
  ) async {
    final res = await _channel.invokeMethod<List<dynamic>>('getPages', {
      'sourceId': sourceId,
      'chapterUrl': chapterUrl,
      'chapterName': chapterName,
    });
    if (res == null) return [];
    return res.map((e) => e.toString()).toList();
  }
}

class MihonScreen extends StatefulWidget {
  const MihonScreen({super.key});

  @override
  State<MihonScreen> createState() => _MihonScreenState();
}

class _MihonScreenState extends State<MihonScreen> {
  bool _loading = true;
  String? _error;
  List<MihonMap> _extensions = [];

  @override
  void initState() {
    super.initState();
    _loadExtensions();
  }

  Future<void> _loadExtensions() async {
    setState(() {
      _loading = true;
      _error = null;
    });
    try {
      final exts = await MihonBridge.getExtensions();
      setState(() {
        _extensions = exts;
        _loading = false;
      });
    } catch (e) {
      setState(() {
        _error = e.toString();
        _loading = false;
      });
    }
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(
        title: const Text('Mihon Manga'),
        actions: [
          IconButton(
            icon: const Icon(Icons.refresh),
            onPressed: _loadExtensions,
          ),
        ],
      ),
      body: _loading
          ? const Center(child: CircularProgressIndicator())
          : _error != null
              ? Center(
                  child: Padding(
                    padding: const EdgeInsets.all(16),
                    child: Text('Error: $_error'),
                  ),
                )
              : _extensions.isEmpty
                  ? const Center(
                      child: Text(
                        'Kono Mihon extension installed nei.\nPhone-e Mihon extension APK install kore refresh koro.',
                        textAlign: TextAlign.center,
                      ),
                    )
                  : ListView.builder(
                      itemCount: _extensions.length,
                      itemBuilder: (context, index) {
                        final ext = _extensions[index];
                        final sources = (ext['sources'] as List<dynamic>? ?? [])
                            .map((s) => MihonMap.from(s as Map))
                            .toList();
                        return ExpansionTile(
                          title: Text(ext['name']?.toString() ?? 'Unknown'),
                          subtitle: Text(
                            'v${ext['versionName'] ?? ''} • ${sources.length} source(s)',
                          ),
                          children: sources.map((src) {
                            return ListTile(
                              title: Text(src['name']?.toString() ?? ''),
                              subtitle: Text(
                                (src['lang']?.toString() ?? '').toUpperCase(),
                              ),
                              trailing: const Icon(Icons.chevron_right),
                              onTap: () {
                                Navigator.push(
                                  context,
                                  MaterialPageRoute(
                                    builder: (_) => MihonSearchScreen(
                                      sourceId: src['id'].toString(),
                                      sourceName: src['name'].toString(),
                                    ),
                                  ),
                                );
                              },
                            );
                          }).toList(),
                        );
                      },
                    ),
    );
  }
}

class MihonSearchScreen extends StatefulWidget {
  final String sourceId;
  final String sourceName;

  const MihonSearchScreen({
    super.key,
    required this.sourceId,
    required this.sourceName,
  });

  @override
  State<MihonSearchScreen> createState() => _MihonSearchScreenState();
}

class _MihonSearchScreenState extends State<MihonSearchScreen> {
  final _controller = TextEditingController();
  bool _loading = false;
  String? _error;
  List<MihonMap> _results = [];

  Future<void> _doSearch() async {
    final q = _controller.text.trim();
    if (q.isEmpty) return;
    setState(() {
      _loading = true;
      _error = null;
    });
    try {
      final list = await MihonBridge.search(widget.sourceId, q);
      setState(() {
        _results = list;
        _loading = false;
      });
    } catch (e) {
      setState(() {
        _error = e.toString();
        _loading = false;
      });
    }
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(title: Text(widget.sourceName)),
      body: Column(
        children: [
          Padding(
            padding: const EdgeInsets.all(12),
            child: Row(
              children: [
                Expanded(
                  child: TextField(
                    controller: _controller,
                    decoration: const InputDecoration(
                      hintText: 'Search manga...',
                      border: OutlineInputBorder(),
                    ),
                    onSubmitted: (_) => _doSearch(),
                  ),
                ),
                const SizedBox(width: 8),
                IconButton.filled(
                  icon: const Icon(Icons.search),
                  onPressed: _doSearch,
                ),
              ],
            ),
          ),
          Expanded(
            child: _loading
                ? const Center(child: CircularProgressIndicator())
                : _error != null
                    ? Center(child: Text('Error: $_error'))
                    : GridView.builder(
                        padding: const EdgeInsets.all(12),
                        gridDelegate:
                            const SliverGridDelegateWithFixedCrossAxisCount(
                          crossAxisCount: 3,
                          childAspectRatio: 0.65,
                          crossAxisSpacing: 8,
                          mainAxisSpacing: 8,
                        ),
                        itemCount: _results.length,
                        itemBuilder: (context, index) {
                          final m = _results[index];
                          final thumb = m['thumbnailUrl']?.toString() ?? '';
                          final title = m['title']?.toString() ?? '';
                          return GestureDetector(
                            onTap: () {
                              Navigator.push(
                                context,
                                MaterialPageRoute(
                                  builder: (_) => MihonChaptersScreen(
                                    sourceId: widget.sourceId,
                                    mangaUrl: m['url'].toString(),
                                    mangaTitle: title,
                                  ),
                                ),
                              );
                            },
                            child: Column(
                              crossAxisAlignment: CrossAxisAlignment.stretch,
                              children: [
                                Expanded(
                                  child: ClipRRect(
                                    borderRadius: BorderRadius.circular(8),
                                    child: thumb.isNotEmpty
                                        ? Image.network(
                                            thumb,
                                            fit: BoxFit.cover,
                                            errorBuilder: (_, __, ___) =>
                                                const Icon(Icons.broken_image),
                                          )
                                        : const Icon(Icons.book),
                                  ),
                                ),
                                const SizedBox(height: 4),
                                Text(
                                  title,
                                  maxLines: 2,
                                  overflow: TextOverflow.ellipsis,
                                  style: const TextStyle(fontSize: 12),
                                ),
                              ],
                            ),
                          );
                        },
                      ),
          ),
        ],
      ),
    );
  }
}

class MihonChaptersScreen extends StatefulWidget {
  final String sourceId;
  final String mangaUrl;
  final String mangaTitle;

  const MihonChaptersScreen({
    super.key,
    required this.sourceId,
    required this.mangaUrl,
    required this.mangaTitle,
  });

  @override
  State<MihonChaptersScreen> createState() => _MihonChaptersScreenState();
}

class _MihonChaptersScreenState extends State<MihonChaptersScreen> {
  bool _loading = true;
  String? _error;
  List<MihonMap> _chapters = [];

  @override
  void initState() {
    super.initState();
    _loadChapters();
  }

  Future<void> _loadChapters() async {
    try {
      final list = await MihonBridge.getChapters(
        widget.sourceId,
        widget.mangaUrl,
        widget.mangaTitle,
      );
      setState(() {
        _chapters = list;
        _loading = false;
      });
    } catch (e) {
      setState(() {
        _error = e.toString();
        _loading = false;
      });
    }
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(title: Text(widget.mangaTitle)),
      body: _loading
          ? const Center(child: CircularProgressIndicator())
          : _error != null
              ? Center(child: Text('Error: $_error'))
              : ListView.separated(
                  itemCount: _chapters.length,
                  separatorBuilder: (_, __) => const Divider(height: 1),
                  itemBuilder: (context, index) {
                    final ch = _chapters[index];
                    final name = ch['name']?.toString() ?? 'Chapter';
                    return ListTile(
                      title: Text(name),
                      trailing: const Icon(Icons.play_arrow),
                      onTap: () {
                        Navigator.push(
                          context,
                          MaterialPageRoute(
                            builder: (_) => MihonReaderScreen(
                              sourceId: widget.sourceId,
                              chapterUrl: ch['url'].toString(),
                              chapterName: name,
                            ),
                          ),
                        );
                      },
                    );
                  },
                ),
    );
  }
}

class MihonReaderScreen extends StatefulWidget {
  final String sourceId;
  final String chapterUrl;
  final String chapterName;

  const MihonReaderScreen({
    super.key,
    required this.sourceId,
    required this.chapterUrl,
    required this.chapterName,
  });

  @override
  State<MihonReaderScreen> createState() => _MihonReaderScreenState();
}

class _MihonReaderScreenState extends State<MihonReaderScreen> {
  bool _loading = true;
  String? _error;
  List<String> _pages = [];

  @override
  void initState() {
    super.initState();
    _loadPages();
  }

  Future<void> _loadPages() async {
    try {
      final urls = await MihonBridge.getPages(
        widget.sourceId,
        widget.chapterUrl,
        widget.chapterName,
      );
      setState(() {
        _pages = urls;
        _loading = false;
      });
    } catch (e) {
      setState(() {
        _error = e.toString();
        _loading = false;
      });
    }
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      backgroundColor: Colors.black,
      appBar: AppBar(title: Text(widget.chapterName)),
      body: _loading
          ? const Center(child: CircularProgressIndicator())
          : _error != null
              ? Center(
                  child: Text(
                    'Error: $_error',
                    style: const TextStyle(color: Colors.white),
                  ),
                )
              : ListView.builder(
                  itemCount: _pages.length,
                  itemBuilder: (context, index) {
                    return InteractiveViewer(
                      child: Image.network(
                        _pages[index],
                        fit: BoxFit.fitWidth,
                        loadingBuilder: (context, child, progress) {
                          if (progress == null) return child;
                          return const SizedBox(
                            height: 300,
                            child: Center(child: CircularProgressIndicator()),
                          );
                        },
                        errorBuilder: (_, __, ___) => const SizedBox(
                          height: 150,
                          child: Center(
                            child: Icon(
                              Icons.broken_image,
                              color: Colors.white54,
                            ),
                          ),
                        ),
                      ),
                    );
                  },
                ),
    );
  }
}
