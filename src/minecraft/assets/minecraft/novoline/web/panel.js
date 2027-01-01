'use strict';

const byId = id => document.getElementById(id);
const labels = {ALL: '全部', COMBAT: '战斗', MOVEMENT: '移动', PLAYER: '玩家',
    VISUALS: '视觉', EXPLOITS: '特殊', MISC: '其他'};
const enabled = byId('enabled');
const fields = byId('settings');
const search = byId('search');
let modules = [];
let category = 'ALL';
let selected = null;
let generation = 0;
let polling = false;
let pending = 0;
let noticeTimer;

function element(tag, text) {
    const node = document.createElement(tag);
    if (text !== undefined) node.textContent = text;
    return node;
}

function notify(text) {
    const notice = byId('notice');
    notice.textContent = text;
    notice.hidden = false;
    clearTimeout(noticeTimer);
    noticeTimer = setTimeout(() => notice.hidden = true, 4500);
}

function connection(online) {
    byId('status').textContent = online ? '已连接 · 本机' : '连接中断，正在重试';
    byId('status').classList.toggle('live', online);
    document.querySelector('section').inert = !online;
}

async function refresh() {
    if (polling || pending) return;
    const started = generation;
    polling = true;
    try {
        const response = await fetch('/api/state', {cache: 'no-store'});
        if (!response.ok) throw new Error();
        const state = await response.json();
        if (started !== generation) return;
        modules = state;
        connection(true);
        render();
    } catch {
        connection(false);
    } finally {
        polling = false;
        if (started !== generation) refresh();
    }
}

async function submit(change) {
    generation++;
    pending++;
    try {
        const response = await fetch('/api/change', {
            method: 'POST',
            headers: {'Content-Type': 'application/json', 'X-Novoline': '1'},
            body: JSON.stringify(change)
        });
        if (response.status === 409) notify('客户端已更新此项，请检查最新值后重试。');
        else if (!response.ok) notify('更改未确认，请检查输入和客户端状态。');
    } catch {
        connection(false);
    } finally {
        pending--;
        refresh();
    }
}

function makeField(moduleId, setting) {
    const row = element('div');
    row.className = 'field';
    const controls = element('div');
    controls.className = 'controls';
    row.append(element('span', setting.name), controls);
    let current = setting.value;
    let editing = false;
    let show;

    function input(type, title = setting.name) {
        const node = element('input');
        node.type = type;
        node.setAttribute('aria-label', title);
        controls.append(node);
        return node;
    }

    function commit(value) {
        editing = false;
        if (JSON.stringify(value) !== JSON.stringify(current)) {
            submit({module: moduleId, setting: setting.id, expected: current, value});
        }
    }

    function editor(node, read) {
        node.oninput = () => editing = true;
        node.onchange = () => {
            if (node.checkValidity()) commit(read());
            else {
                notify('请输入范围和步长允许的数值。');
                editing = false;
                show(current);
            }
        };
        node.onblur = () => editing = false;
        node.onkeydown = event => {
            if (event.key === 'Enter' && !event.isComposing) node.blur();
            if (event.key === 'Escape') {
                show(current);
                node.blur();
            }
        };
    }

    switch (setting.type) {
        case 'CHECKBOX': {
            const check = input('checkbox');
            check.setAttribute('role', 'switch');
            check.onchange = () => commit(check.checked);
            show = value => check.checked = value;
            break;
        }
        case 'SLIDER':
        case 'BINDABLE': {
            const bind = setting.type === 'BINDABLE';
            const slider = bind ? null : input('range');
            const number = input('number');
            number.required = true;
            number.min = bind ? -100 : setting.min;
            number.max = bind ? 255 : setting.max;
            // Native HTML steps start at min. ClickGUI rounds around zero and clamps to the ends.
            const aligned = n => Math.abs(n / setting.step - Math.round(n / setting.step)) < 1e-6;
            const custom = !bind && (!aligned(setting.min) || !aligned(setting.max));
            number.step = bind ? 1 : custom ? 'any' : setting.step;
            editor(number, () => number.valueAsNumber);
            if (slider) {
                slider.min = number.min;
                slider.max = number.max;
                slider.step = number.step;
                slider.oninput = () => {
                    editing = true;
                    const rounded = Math.round(slider.valueAsNumber / setting.step) * setting.step;
                    number.value = custom ? Math.max(setting.min, Math.min(setting.max, rounded)) : slider.value;
                };
                slider.onchange = () => commit(number.valueAsNumber);
                slider.onblur = () => editing = false;
            }
            controls.append(element('small', bind ? 'LWJGL 键码 1–255 · 0 解绑 · 鼠标 -100 至 -1'
                : number.min + ' – ' + number.max + ' · 步长 ' + setting.step));
            show = value => {
                number.value = value;
                if (slider) slider.value = value;
            };
            break;
        }
        case 'COMBOBOX': {
            const select = element('select');
            select.setAttribute('aria-label', setting.name);
            setting.options.forEach(option => select.add(new Option(option, option)));
            select.onchange = () => commit(select.value);
            controls.append(select);
            show = value => select.value = value;
            break;
        }
        case 'SELECTBOX': {
            const choices = setting.options.map(option => {
                const label = element('label');
                label.className = 'choice';
                const check = element('input');
                check.type = 'checkbox';
                check.onchange = () => commit(check.checked ? [...current, option] : current.filter(x => x !== option));
                label.append(check, option);
                controls.append(label);
                return check;
            });
            show = value => choices.forEach((check, i) => check.checked = value.includes(setting.options[i]));
            break;
        }
        case 'TEXTBOX': {
            const text = input('text');
            text.maxLength = 256;
            text.autocomplete = 'off';
            editor(text, () => text.value);
            show = value => { if (text.value !== value) text.value = value; };
            break;
        }
        case 'COLOR_PICKER': {
            const color = input('color');
            const hex = element('code');
            controls.append(hex);
            color.oninput = () => {
                editing = true;
                hex.textContent = color.value;
            };
            color.onchange = () => commit(color.value);
            color.onblur = () => editing = false;
            show = value => hex.textContent = color.value = value;
            break;
        }
    }

    row.sync = value => {
        if (!editing) {
            current = value;
            show(value);
        }
    };
    return row;
}

function render() {
    const query = search.value.trim().toLowerCase();
    const matches = modules.filter(m => (category === 'ALL' || m.category === category)
        && [m.name, m.id, ...m.settings.map(s => s.name)].some(name => name.toLowerCase().includes(query)));
    const active = matches.find(m => m.id === selected) || matches[0];
    selected = active ? active.id : null;
    byId('count').textContent = matches.length + ' / ' + modules.length;

    const list = byId('modules');
    const ids = JSON.stringify(matches.map(m => m.id));
    if (list.dataset.ids !== ids) {
        list.dataset.ids = ids;
        list.replaceChildren(...matches.map(m => {
            const button = element('button');
            button.onclick = () => {
                selected = m.id;
                render();
            };
            return button;
        }));
        list.scrollTop = 0;
    }
    matches.forEach((m, i) => {
        const button = list.children[i];
        button.textContent = m.name;
        button.classList.toggle('on', m.enabled);
        button.setAttribute('aria-pressed', m.id === selected);
    });

    byId('power').hidden = !active;
    byId('category').textContent = active ? active.category : 'CLICKGUI';
    byId('name').textContent = active ? active.name : modules.length ? '未找到匹配模块' : '等待模块加载';
    if (!active) {
        fields.replaceChildren();
        return;
    }
    enabled.checked = active.enabled;
    enabled.onchange = () => submit({module: active.id, expected: active.enabled, value: enabled.checked});

    // Keep focused controls and unfinished drafts alive across polls and supplier changes.
    const remaining = new Map([...fields.children].map(row => [row.dataset.key, row]));
    active.settings.forEach(({value, ...meta}, i) => {
        const key = JSON.stringify([active.id, meta]);
        const row = remaining.get(key) || makeField(active.id, {...meta, value});
        remaining.delete(key);
        row.dataset.key = key;
        if (row !== fields.children[i]) fields.insertBefore(row, fields.children[i] || null);
        row.sync(value);
    });
    remaining.forEach(row => row.remove());
}

for (const [code, name] of Object.entries(labels)) {
    const button = element('button', name);
    button.setAttribute('aria-pressed', code === category);
    button.onclick = () => {
        category = code;
        for (const item of byId('categories').children) item.setAttribute('aria-pressed', item === button);
        render();
    };
    byId('categories').append(button);
}
search.oninput = render;
refresh();
setInterval(refresh, 700);
