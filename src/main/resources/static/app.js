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
    excluir.onclick = async () => {
        if (!confirm('Excluir ' + item.descricao + '?')) return;
        try {
            const resposta = await fetch(api + '/' + item.id, {method:'DELETE'});
            if (!resposta.ok) throw Error();
            carregar();
        } catch {
            el('estado').textContent = 'Não foi possível confirmar a exclusão. Atualize o extrato.';
        }
    };
    row.append(info, valor, editar, excluir);
    return row;
}

async function carregar() {
    const atual = ++consulta;
    const filtros = new URLSearchParams({categoria:el('busca').value});
    if (el('mes').value) filtros.set('mes', el('mes').value);
    el('estado').textContent = 'Carregando…';
    el('lista').replaceChildren();
    for (const id of ['receitas','despesas','saldo']) el(id).textContent = '—';
    try {
        const resposta = await fetch(api + '?' + filtros);
        if (!resposta.ok) throw Error();
        const itens = await resposta.json();
        if (atual !== consulta) return;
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
    } catch {
        if (atual === consulta) el('estado').textContent = 'Erro ao consultar o extrato. Verifique a conexão.';
    }
}

form.onsubmit = async event => {
    event.preventDefault();
    el('salvar').disabled = true;
    try {
        const resposta = await fetch(editando ? api + '/' + editando : api, {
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
el('mes').onchange = el('busca').oninput = carregar;
el('limpar').onclick = () => {
    el('mes').value = el('busca').value = '';
    carregar();
};
carregar();
