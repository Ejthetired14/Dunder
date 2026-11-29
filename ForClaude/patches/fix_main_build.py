#!/usr/bin/env python3
"""T-MAIN-BUILD-FIX: remove stray edit-tool text left by merge 526328b (DATA-2).
Run from the repo root on a branch cut from main:  python3 ForClaude/patches/fix_main_build.py
Safe to run twice. Afterwards:  grep -rn oldString app ForClaude   must print nothing."""
import re, pathlib
B = 'app/src/main/java/com/agoria/app/'
G = '","oldString">'

def rw(path, fn):
    p = pathlib.Path(path); s = p.read_text(); n = fn(s)
    if n != s: p.write_text(n); print('fixed', path)

def repo(s):
    # drop the 3 garbage lines; keep the messagesFor declaration glued onto the 3rd
    return re.sub(re.escape(G) + r'\n.*\n",.path.:.*?(    fun messagesFor)', r'\1', s, flags=re.S)

def daos(s):
    a = s.find('\n' + G + '\n    @Query("SELECT * FROM diary_entries WHERE agentId')
    if a >= 0:
        b = s.index('\n    @Query("SELECT * FROM diary_entries WHERE agentId = :agentId ORDER BY createdAt DESC LIMIT :limit OFFSET :offset")')
        s = s[:a] + '\n' + s[b:]
    a = s.find('\n' + G + '\n    @Query("SELECT * FROM diary_entries ORDER BY createdAt ASC")')
    if a >= 0:
        b = s.index('\n\n@Dao\ninterface MessageDao')
        s = s[:a] + '\n\n    @Query("SELECT * FROM diary_entries ORDER BY createdAt ASC")\n    suspend fun getAll(): List<DiaryEntryEntity>\n}' + s[b:]
    return s

def runtime(s):
    a = s.find('        val memories = repo.memoryDao().recentForAgent(agent.id, 14)')
    if a >= 0:
        b = s.index('        val tasks = repo.tasksFor(agent.id).first()')
        s = s[:a] + '        val memories = repo.memoriesFor(agent.id).first().take(14)\n        val messages = repo.messagesFor(agent.id).first().takeLast(14)\n' + s[b:]
    a = s.find('            .reversed()\n' + G)
    if a >= 0:
        b = s.index('        val agentRevenue = repo.totalRevenueForAgent')
        s = s[:a] + '            .reversed()\n\n' + s[b:]
    m = '        return result.summary\n    }\n\n        val agent = repo.agent(approval.agentId)'
    if m in s:
        s = s.replace(m, '        return result.summary\n    }\n\n    // ---------------------------------------------------------------- approvals\n\n    private suspend fun executeApproval(approval: ApprovalEntity) {\n        val agent = repo.agent(approval.agentId)')
    if "else -> \"Failed: unknown approval type" not in s:
        o = '    }\n\n        val ok = !outcome'
        o = '            }\n        }\n\n        val ok = !outcome'
        assert o in s
        s = s.replace(o, '            }\n\n            else -> "Failed: unknown approval type \'${approval.type}\'."\n        }\n\n        val ok = !outcome', 1)
    return s

def plan(s):
    a = s.find(G)
    if a < 0: return s
    b = s.index('### DATA-3 - Backup and restore')
    s = s[:a].rstrip('\n') + '\n\n' + s[b:]
    return s.replace('`repo.memoryDao().recentForAgent(agent.id, 14)`', '`repo.memoriesFor(agent.id).first().take(14)` (still unbounded; a limited memory query is still to do)')

rw(B + 'data/Repository.kt', repo)
rw(B + 'data/Daos.kt', daos)
rw(B + 'core/AgentRuntime.kt', runtime)
rw('ForClaude/CLAUDE_BACKEND_PLAN.md', plan)
