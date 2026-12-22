const el = id => document.getElementById(id);
const api = '/api/transacoes';
const modal = document.querySelector('dialog');
const form = document.querySelector('form');
let editando, consulta = 0;

function reais(n) {
    const valor = n < 0n ? -n : n;
    return (n < 0n ? '−' : '') + 'R$ ' + (valor / 100n).toLocaleString('pt-BR')
        + ',' + String(valor % 100n).padStart(2, '0');
}

function abrir(item) {
    editando = item?.id;
    form.reset();
    form.querySelector('h2').textContent = item ? 'Editar transação' : 'Nova transação';
    form.querySelector('p').textContent = '';
    const hoje = new Date();
    hoje.setMinutes(hoje.getMinutes() - hoje.getTimezoneOffset());
    form.elements.data.value = hoje.toISOString().slice(0, 10);
    if (item) {
        for (const campo of form.elements) {
            if (campo.name) campo.value = item[campo.name];
        }
    }
    modal.showModal();
}

function linha(item, centavos) {
    const row = document.createElement('div');
    row.className = 'linha';
    const info = document.createElement('div');
    info.textContent = item.descricao;
    const detalhe = document.createElement('small');
    detalhe.textContent = item.data.split('-').reverse().join('/') + ' · ' + item.categoria;
    info.append(detalhe);
    const valor = document.createElement('strong');
    valor.className = item.tipo;
    valor.textContent = reais(centavos);
    const editar = document.createElement('button');
    editar.textContent = 'Editar';
    editar.onclick = () => abrir(item);
    const excluir = document.createElement('button');
    excluir.textContent = 'Excluir';
    excluir.onclick = () => pedirExclusao(item, centavos);
    row.append(info, valor, editar, excluir);
    return row;
}

const remover = el('remover');
const confirmar = el('confirmar');
const voltar = el('voltar');
voltar.onclick = () => remover.close();
remover.oncancel = event => {
    if (confirmar.disabled) event.preventDefault();
};

function pedirExclusao(item, centavos) {
    el('resumo').textContent = item.descricao + ' · ' + reais(centavos) +
        ' · ' + item.data.split('-').reverse().join('/');
    el('falha').textContent = '';
    confirmar.onclick = async () => {
        confirmar.disabled = voltar.disabled = true;
        confirmar.textContent = 'Excluindo…';
        try {
            const resposta = await requisicao(api + '/' + item.id, {method:'DELETE'});
            if (!resposta.ok) throw Error();
            remover.close();
            await carregar();
        } catch {
            el('falha').textContent = 'Não foi possível confirmar a exclusão. Atualize o extrato.';
        } finally {
            confirmar.disabled = voltar.disabled = false;
            confirmar.textContent = 'Excluir';
        }
    };
    remover.showModal();
}

let transacoes = [];
const nomesMeses = ['Janeiro', 'Fevereiro', 'Março', 'Abril', 'Maio', 'Junho',
    'Julho', 'Agosto', 'Setembro', 'Outubro', 'Novembro', 'Dezembro'];
nomesMeses.forEach((nome, i) => el('mes').add(new Option(nome, String(i + 1).padStart(2, '0'))));

function atualizarAnos() {
    const seletor = el('ano');
    const anterior = seletor.value;
    const anos = new Set(transacoes.map(item => item.data.slice(0, 4)));
    const atual = new Date().getFullYear();
    for (let ano = atual - 5; ano <= atual + 5; ano++) anos.add(String(ano));
    if (anterior) anos.add(anterior);
    seletor.replaceChildren(new Option('Todos os anos', ''));
    for (const ano of [...anos].sort().reverse()) seletor.add(new Option(ano, ano));
    seletor.value = anterior;
}

function filtrar() {
    const mes = el('mes').value;
    const ano = el('ano').value;
    const busca = el('busca').value.trim().toLowerCase();
    const itens = transacoes.filter(t =>
        (!ano || t.data.slice(0, 4) === ano) &&
        (!mes || t.data.slice(5, 7) === mes) &&
        t.categoria.toLowerCase().includes(busca));
    el('lista').replaceChildren();
    graficos(itens);
    let receitas = 0n, despesas = 0n;
    for (const item of itens) {
        const centavos = BigInt(item.valor.replace('.', ''));
        const entrada = item.tipo === 'RECEITA';
        if (entrada) receitas += centavos;
        else despesas += centavos;
        el('lista').append(linha(item, entrada ? centavos : -centavos));
    }
    el('receitas').textContent = reais(receitas);
    el('despesas').textContent = reais(despesas);
    el('saldo').textContent = reais(receitas - despesas);
    el('estado').textContent = itens.length ? '' : 'Nenhuma transação encontrada.';
}

async function carregar() {
    const atual = ++consulta;
    el('estado').textContent = 'Carregando…';
    try {
        const resposta = await requisicao(api);
        if (!resposta.ok) throw Error();
        const itens = await resposta.json();
        if (atual !== consulta) return;
        transacoes = itens;
        atualizarAnos();
        filtrar();
        return true;
    } catch {
        if (atual === consulta) {
            transacoes = [];
            filtrar();
            el('estado').textContent = 'Erro ao consultar o extrato. Verifique a conexão.';
        }
    }
}

form.onsubmit = async event => {
    event.preventDefault();
    el('salvar').disabled = true;
    try {
        const resposta = await requisicao(editando ? api + '/' + editando : api, {
            method: editando ? 'PUT' : 'POST',
            headers: {'Content-Type':'application/json'},
            body: JSON.stringify(Object.fromEntries(new FormData(form)))
        });
        if (!resposta.ok) throw Error();
        modal.close();
        carregar();
    } catch {
        form.querySelector('p').textContent = 'Confira os campos e a conexão. Não foi possível confirmar o salvamento.';
    } finally {
        el('salvar').disabled = false;
    }
};
el('novo').onclick = () => abrir();
el('cancelar').onclick = () => modal.close();
el('ano').onchange = el('mes').onchange = el('busca').oninput = filtrar;
el('limpar').onclick = () => {
    el('ano').value = el('mes').value = el('busca').value = '';
    filtrar();
};
const cores = ['#126851','#e49350','#7088cb','#a36598','#90b995','#ac704e'];

function graficos(itens) {
    const categorias = new Map(), meses = new Map();
    let total = 0n;
    for (const t of itens) {
        const valor = BigInt(t.valor.replace('.', ''));
        const mes = t.data.slice(0,7);
        if (!meses.has(mes)) meses.set(mes, {RECEITA:0n, DESPESA:0n});
        meses.get(mes)[t.tipo] += valor;
        if (t.tipo === 'DESPESA') {
            total += valor;
            categorias.set(t.categoria, (categorias.get(t.categoria) || 0n) + valor);
        }
    }
    let inicio = 0;
    const segmentos = [];
    el('legenda').replaceChildren();
    for (const [nome, valor] of [...categorias].sort((a,b)=>Number(b[1]-a[1]))) {
        const cor = cores[segmentos.length % cores.length];
        const parte = Number(valor) / Number(total) * 100;
        segmentos.push(cor + ' ' + inicio + '% ' + (inicio + parte) + '%');
        inicio += parte;
        const botao = document.createElement('button');
        botao.style.borderLeft = '5px solid ' + cor;
        botao.textContent = nome + ' · ' + parte.toFixed(1).replace('.',',') + '%';
        botao.title = reais(valor);
        botao.onclick = () => {
            el('busca').value = nome;
            filtrar();
        };
        el('legenda').append(botao);
    }
    el('anel').style.background = total ? 'conic-gradient(' + segmentos.join(',') + ')' : '#eef2ef';
    el('anel').textContent = total ? reais(total) : 'Sem gastos';
    el('barras').replaceChildren();
    let maior = 1n;
    for (const grupo of meses.values()) {
        for (const n of Object.values(grupo)) if (n > maior) maior = n;
    }
    for (const mes of [...meses.keys()].sort()) {
        const botao = document.createElement('button');
        botao.textContent = mes.split('-').reverse().join('/');
        for (const tipo of ['RECEITA','DESPESA']) {
            const valor = meses.get(mes)[tipo];
            const barra = document.createElement('span');
            barra.textContent = reais(valor);
            barra.className = tipo;
            barra.style.setProperty('--parte', Number(valor) / Number(maior) * 100 + '%');
            barra.setAttribute('aria-label', tipo + ' ' + reais(valor));
            botao.append(barra);
        }
        botao.onclick = () => {
            el('ano').value = mes.slice(0, 4);
            el('mes').value = mes.slice(5, 7);
            filtrar();
        };
        el('barras').append(botao);
    }
    if (!meses.size) el('barras').textContent = 'Sem movimentações';
}

async function requisicao(url, opcoes = {}) {
    if (opcoes.method) {
        const {token} = await (await fetch('/csrf')).json();
        opcoes.headers = {...opcoes.headers, 'X-CSRF-TOKEN':token};
    }
    const resposta = await fetch(url, opcoes);
    if ([401,403].includes(resposta.status)) location.replace('/entrar.html');
    return resposta;
}
el('sair').onclick = async () => {
    await requisicao('/logout', {method:'POST'});
    location.replace('/entrar.html');
};
carregar();
